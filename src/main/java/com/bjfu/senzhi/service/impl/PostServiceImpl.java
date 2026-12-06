package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.PostInteractionCounts;
import com.bjfu.senzhi.dto.PostLikeResult;
import com.bjfu.senzhi.dto.PublicPost;
import com.bjfu.senzhi.dto.PublicPostComment;
import com.bjfu.senzhi.dto.PublicPostDetail;
import com.bjfu.senzhi.entity.ContentReview;
import com.bjfu.senzhi.entity.Post;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.PostMapper;
import com.bjfu.senzhi.service.BizHistoryService;
import com.bjfu.senzhi.service.NotifyService;
import com.bjfu.senzhi.service.PostService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.StatusDict;
import com.bjfu.senzhi.util.BatchDeleteRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationAdapter;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.CharsetEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PostServiceImpl implements PostService {
    private static final Logger LOG = LoggerFactory.getLogger(PostServiceImpl.class);
    private static final int MAX_TITLE_CHARACTERS = 200;
    private static final int MAX_CONTENT_BYTES = 65_535;
    private final PostMapper postMapper;
    private final com.bjfu.senzhi.mapper.PostImageMapper postImageMapper;
    private final com.bjfu.senzhi.service.identify.IdentifyFileService fileService;
    private final com.bjfu.senzhi.mapper.PostRevisionMapper postRevisionMapper;
    private final BizHistoryService history;
    private final RoleService roles;
    private final NotifyService notifications;

    public PostServiceImpl(PostMapper postMapper, BizHistoryService history, RoleService roles,
                           NotifyService notifications,
                           com.bjfu.senzhi.mapper.PostImageMapper postImageMapper,
                           com.bjfu.senzhi.service.identify.IdentifyFileService fileService,
                           com.bjfu.senzhi.mapper.PostRevisionMapper postRevisionMapper) {
        this.postMapper = postMapper;
        this.postRevisionMapper = postRevisionMapper;
        this.postImageMapper = postImageMapper;
        this.fileService = fileService;
        this.history = history;
        this.roles = roles;
        this.notifications = notifications;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Long saveDraft(Long authorId, String category, String title, String content) {
        return saveDraft(authorId, null, category, title, content);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Long saveDraft(Long authorId, Long postId, String category, String title, String content) {
        return saveEditable(authorId, postId, category, title, content).getId();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Post saveEditable(Long authorId, Long postId, String category, String title, String content) {
        return saveEditable(authorId, postId, category, title, content, null);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Post saveEditable(Long authorId, Long postId, String category, String title, String content,
                             java.util.List<Long> imageFileIds) {
        requireWritePermission(authorId, "POST");
        if (!StatusDict.isValid(StatusDict.POST_CATEGORY, category)) {
            throw new BizException(422, "请选择有效的帖子分类");
        }
        String draftTitle = title == null ? null : title.trim();
        if (isBlank(draftTitle) || isBlank(content)) {
            throw new BizException(422, "标题和正文不能为空");
        }
        CharsetEncoder utf8 = StandardCharsets.UTF_8.newEncoder();
        if (!utf8.canEncode(draftTitle) || !utf8.canEncode(content)) {
            throw new BizException(422, "标题和正文须为有效的 Unicode 文本");
        }
        if (draftTitle.codePointCount(0, draftTitle.length()) > MAX_TITLE_CHARACTERS) {
            throw new BizException(422, "标题最多 200 个字符");
        }
        if (content.getBytes(StandardCharsets.UTF_8).length > MAX_CONTENT_BYTES) {
            throw new BizException(422, "正文最多 65,535 个 UTF-8 字节");
        }

        if (postId != null) requirePostId(postId);
        Post draft = postId == null ? new Post() : requireEditable(postMapper.lockOwnedById(postId, authorId));
        draft.setAuthorId(authorId);
        draft.setCategory(category);
        draft.setTitle(draftTitle);
        draft.setContent(content);
        if (postId != null) {
            if (postMapper.updateDraft(draft) != 1) {
                throw new BizException(409, "帖子状态已变化，请刷新后重试");
            }
            if (imageFileIds != null) replaceImages(authorId, draft.getId(), imageFileIds);
            return draft;
        }
        draft.setStatus("DRAFT");
        draft.setCreateBy(authorId);
        if (postMapper.insertDraft(draft) != 1 || draft.getId() == null) {
            throw new BizException(500, "草稿保存失败，请重试");
        }
        history.record(BizHistoryService.OBJ_POST, draft.getId(), null, "DRAFT", "USER", null);
        if (imageFileIds != null) replaceImages(authorId, draft.getId(), imageFileIds);
        return draft;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Post> pageOwned(Long authorId, PageQuery query) {
        return pageOwned(authorId, null, query);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Post> pageOwned(Long authorId, String status, PageQuery query) {
        return pageOwned(authorId, status, null, query);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Post> pageOwned(Long authorId, String status, String keyword, PageQuery query) {
        requireUser(authorId);
        String filter = optionalValue(StatusDict.POST, status);
        String term = keyword(keyword);
        long total = postMapper.countOwned(authorId, filter, term);
        return page(total, query, (offset, limit) -> postMapper.selectOwnedPage(authorId, filter, term, offset, limit));
    }

    @Override
    @Transactional(readOnly = true)
    public Post getOwnedDraft(Long authorId, Long postId) {
        requirePermission(authorId, "POST");
        requirePostId(postId);
        Post post = requireEditable(postMapper.selectOwnedById(postId, authorId));
        if ("REJECTED".equals(post.getStatus())) {
            post.setReviewOpinion(postMapper.latestRejectionOpinion(postId));
        }
        return post;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void submitDraft(Long authorId, Long postId) {
        requireWritePermission(authorId, "POST");
        requirePostId(postId);
        Post post = requirePost(postMapper.selectOwnedById(postId, authorId));
        String original = post.getStatus();
        if (!("DRAFT".equals(original) || "REJECTED".equals(original) || "OFFLINE".equals(original))) {
            throw new BizException(409, "当前状态不能提交审核");
        }
        requireReviewableContent(post);
        if (postMapper.submitOwned(postId, authorId, original) != 1) {
            throw new BizException(409, "帖子状态已变化，请刷新后重试");
        }
        history.record(BizHistoryService.OBJ_POST, postId, original, "REVIEW", "USER", null);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteDraft(Long authorId, Long postId) {
        requireWritePermission(authorId, "POST");
        requirePostId(postId);
        String reason = deleteOwnedDraft(authorId, postId);
        if (reason != null) {
            throw new BizException("记录不存在或已删除".equals(reason) ? 404 : 409, reason);
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public DeleteResult batchDeleteDrafts(Long authorId, List<Long> ids) {
        requireWritePermission(authorId, "POST");
        if (ids == null || ids.isEmpty() || ids.size() > 200 || ids.contains(null)) {
            throw new BizException(422, "请选择 1 至 200 条有效记录");
        }
        return BatchDeleteRunner.run(ids, id -> deleteOwnedDraft(authorId, id));
    }

    private String deleteOwnedDraft(Long authorId, Long id) {
        if (id <= 0) return "无效的帖子 ID";
        Post post = postMapper.lockOwnedById(id, authorId);
        if (post == null) return "记录不存在或已删除";
        if ("PUBLISHED".equals(post.getStatus())) return "已发布的帖子不能删除，请先下架";
        if (!"DRAFT".equals(post.getStatus())) return "仅可删除草稿";
        if (postMapper.hasDraftRelations(id)) return "草稿已有互动、举报或审核记录，不能删除";
        return postMapper.deleteDraft(id, authorId) == 1 ? null : "草稿状态已变化，请刷新后重试";
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void sendOfflineToReview(Long operatorId, Long postId) {
        requireWritePermission(operatorId, "CONTENT_AUDIT");
        requirePostId(postId);
        Post post = requirePost(postMapper.lockForReview(postId));
        if (!"OFFLINE".equals(post.getStatus())) {
            throw new BizException(409, "只有已下架的帖子可以重新送审");
        }
        requireReviewableContent(post);
        if (postMapper.sendOfflineToReview(postId, operatorId) != 1) {
            throw new BizException(409, "帖子状态已变化，请刷新后重试");
        }
        history.record(BizHistoryService.OBJ_POST, postId, "OFFLINE", "REVIEW", "ADMIN", null);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<PublicPost> pagePublished(String category, String keyword, PageQuery query) {
        String filter = optionalValue(StatusDict.POST_CATEGORY, category);
        String term = keyword(keyword);
        PageResult<PublicPost> page = page(postMapper.countPublished(filter, term), query,
                (offset, limit) -> postMapper.selectPublishedPage(filter, term, offset, limit));
        fillInteractionCounts(page.getList());
        return page;
    }

    @Override
    @Transactional(readOnly = true)
    public PublicPost getPublished(Long postId) {
        requirePostId(postId);
        PublicPost post = postMapper.selectPublishedById(postId);
        if (post == null) {
            throw new BizException(404, "未找到已发布的帖子");
        }
        fillInteractionCounts(Collections.singletonList(post));
        return post;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PublicPostDetail getPublishedDetail(Long postId, Long viewerId, PageQuery comments) {
        PublicPost post = getPublished(postId);
        PageResult<PublicPostComment> page = page(post.getCommentCount(), comments,
                (offset, limit) -> postMapper.selectPublicComments(postId, offset, limit));
        boolean liked = viewerId != null && Integer.valueOf(0).equals(postMapper.selectLikeDeleted(postId, viewerId));
        return new PublicPostDetail(post, page, liked);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void comment(Long userId, Long postId, String content) {
        requireInteractionPermission(userId);
        String text = content == null ? "" : content.trim();
        if (isBlank(text) || text.codePointCount(0, text.length()) > 1000) {
            throw new BizException(422, "评论须填写 1–1000 个字符");
        }
        requirePostId(postId);
        // 公共权限已锁住账号，此处复查启用状态。
        if (postMapper.lockCommentAuthor(userId) == null) {
            throw new BizException(401, "登录账号不可用");
        }
        requirePublishedForInteraction(postId);
        if (postMapper.hasRecentComment(userId)) {
            throw new BizException(429, "评论过于频繁，请稍后再试");
        }
        if (postMapper.insertComment(postId, userId, text) != 1) {
            throw new BizException(409, "评论发布失败，请重试");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PostLikeResult setLiked(Long userId, Long postId, boolean liked) {
        requireInteractionPermission(userId);
        requirePublishedForInteraction(postId);
        Integer previous = postMapper.selectLikeDeleted(postId, userId);
        int target = liked ? 0 : 1;
        if (previous == null) {
            if (liked && postMapper.insertLike(postId, userId) != 1) {
                throw new BizException(409, "点赞失败，请重试");
            }
        } else if (previous != target && postMapper.updateLikeDeleted(postId, userId, target) != 1) {
            throw new BizException(409, "点赞状态已变化，请重试");
        }
        return new PostLikeResult(liked, postMapper.countActiveLikes(postId));
    }

    private void requireInteractionPermission(Long userId) {
        // POST = 参与社区互动（发帖/评论/点赞），不是 HTTP 请求方法。
        requireWritePermission(userId, "POST");
    }

    private void requirePublishedForInteraction(Long postId) {
        requirePostId(postId);
        // 与审核下架及举报处理共用帖子行锁。
        Post post = postMapper.lockForReview(postId);
        if (post == null || !"PUBLISHED".equals(post.getStatus())) {
            throw new BizException(404, "未找到已发布的帖子");
        }
    }

    private void fillInteractionCounts(List<PublicPost> posts) {
        if (posts.isEmpty()) {
            return;
        }
        List<Long> ids = posts.stream().map(PublicPost::getId).collect(Collectors.toList());
        Map<Long, PostInteractionCounts> counts = postMapper.selectInteractionCounts(ids).stream()
                .collect(Collectors.toMap(PostInteractionCounts::getPostId, Function.identity()));
        for (PublicPost post : posts) {
            post.setInteractionCounts(counts.get(post.getId()));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Post> pageReviewQueue(Long operatorId, String status, String category, String keyword,
                                            PageQuery query) {
        requirePermission(operatorId, "CONTENT_AUDIT");
        String requested = optionalValue(StatusDict.POST, status);
        String state = requested == null ? "REVIEW" : requested;
        String filter = optionalValue(StatusDict.POST_CATEGORY, category);
        String term = keyword(keyword);
        return page(postMapper.countReviewQueue(state, filter, term), query,
                (offset, limit) -> postMapper.selectReviewQueue(state, filter, term, offset, limit));
    }

    @Override
    @Transactional(readOnly = true)
    public Post getForReview(Long operatorId, Long postId) {
        requirePermission(operatorId, "CONTENT_AUDIT");
        requirePostId(postId);
        return requirePost(postMapper.selectForReview(postId));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Map<String, Object> review(Long operatorId, Long postId, String result, String opinion) {
        requireWritePermission(operatorId, "CONTENT_AUDIT");
        requirePostId(postId);
        if (!StatusDict.isValid(StatusDict.REVIEW_RESULT, result)) {
            throw new BizException(422, "请选择有效的审核结果");
        }
        String reason = reviewOpinion(opinion);
        Post locked = requirePost(postMapper.lockForReview(postId));
        if ("REVISION_REVIEW".equals(locked.getStatus())) {
            return reviewRevision(operatorId, postId, locked, result, opinion, reason);
        }
        boolean offline = "OFFLINE".equals(result);
        boolean rejected = "REJECT".equals(result);
        String expected = offline ? "PUBLISHED" : "REVIEW";
        String newStatus = offline ? "OFFLINE" : rejected ? "REJECTED" : "PUBLISHED";

        Post post = locked;
        if (!expected.equals(post.getStatus())) {
            throw new BizException(409, "当前帖子状态不能执行该审核操作");
        }
        if (!offline) {
            requireReviewableContent(post);
        }
        if (postMapper.finishReview(postId, operatorId, expected, newStatus, reason) != 1) {
            throw new BizException(409, "帖子状态已变化，请刷新后重试");
        }
        ContentReview review = new ContentReview(postId, operatorId, result, reason);
        if (postMapper.insertReview(review) != 1 || review.getId() == null) {
            throw new BizException(500, "审核记录保存失败");
        }
        history.record(BizHistoryService.OBJ_POST, postId, expected, newStatus, "ADMIN", reason);
        if (rejected) {
            // 帖子行锁串行化审核，锁定读取得包含本次记录的最新退回轮次。
            int round = postMapper.selectRejectionIds(postId).size();
            notifyAfterCommit(post.getAuthorId(), postId, round, reason);
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", postId);
        response.put("status", newStatus);
        response.put("reviewId", review.getId());
        return response;
    }

    private void requireReviewableContent(Post post) {
        if (!StatusDict.isValid(StatusDict.POST_CATEGORY, post.getCategory())
                || isBlank(post.getTitle()) || isBlank(post.getContent())) {
            throw new BizException(409, "帖子内容不完整");
        }
    }

    private String reviewOpinion(String opinion) {
        if (isBlank(opinion)) {
            throw new BizException(422, "请填写审核意见");
        }
        String reason = opinion.trim();
        if (reason.codePointCount(0, reason.length()) > 500
                || !StandardCharsets.UTF_8.newEncoder().canEncode(reason)) {
            throw new BizException(422, "审核意见最多 500 个有效字符");
        }
        return reason;
    }

    private void notifyAfterCommit(Long authorId, Long postId, int round, String reason) {
        String key = NotifyService.BIZ_REVIEW_RETURN + "#" + postId + "#R" + round;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter() {
            @Override
            public void afterCommit() {
                try {
                    notifications.push(authorId, NotifyService.BIZ_REVIEW_RETURN, postId, key,
                            "帖子审核退回", reason);
                } catch (RuntimeException e) {
                    LOG.warn("帖子退回通知失败，postId={}", postId, e);
                }
            }
        });
    }

    /** 校验图片属于作者本人且为图像，然后整体替换本帖图片（最多 6 张）。 */
    private void replaceImages(Long authorId, Long postId, java.util.List<Long> imageFileIds) {
        java.util.List<Long> cleaned = new java.util.ArrayList<Long>();
        for (Long fileId : imageFileIds) {
            if (fileId != null && fileId > 0 && !cleaned.contains(fileId)) cleaned.add(fileId);
        }
        if (cleaned.size() > 6) throw new BizException(422, "最多上传 6 张图片");
        for (Long fileId : cleaned) {
            com.bjfu.senzhi.entity.identify.FileInfo info = fileService.metadataMine(authorId, fileId);
            if (!"IMAGE".equals(info.getMediaType())) throw new BizException(422, "帖子图片只支持图像文件");
        }
        postImageMapper.deleteByPost(postId);
        int sort = 0;
        for (Long fileId : cleaned) postImageMapper.insert(postId, fileId, authorId, sort++);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<Long> imageFileIds(Long postId) {
        return postId == null ? java.util.Collections.<Long>emptyList() : postImageMapper.listFileIds(postId);
    }

    @Override
    @Transactional(readOnly = true)
    public Long imageUploader(Long postId, Long fileId) {
        return postImageMapper.uploaderOf(postId, fileId);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Post saveRevision(Long authorId, Long postId, String category, String title, String content,
                             java.util.List<Long> imageFileIds) {
        requireWritePermission(authorId, "POST");
        requirePostId(postId);
        String t = title == null ? null : title.trim();
        if (isBlank(t) || isBlank(content)) {
            throw new BizException(422, "标题和正文不能为空");
        }
        if (t.codePointCount(0, t.length()) > MAX_TITLE_CHARACTERS) {
            throw new BizException(422, "标题最多 200 个字符");
        }
        if (content.getBytes(StandardCharsets.UTF_8).length > MAX_CONTENT_BYTES) {
            throw new BizException(422, "正文最多 65,535 个 UTF-8 字节");
        }
        Post post = requirePost(postMapper.lockOwnedById(postId, authorId));
        String status = post.getStatus();
        if (!"PUBLISHED".equals(status) && !"REVISION_REVIEW".equals(status)) {
            throw new BizException(409, "只有已发布的帖子可以提交修改");
        }
        java.util.List<Long> cleaned = new java.util.ArrayList<Long>();
        if (imageFileIds != null) {
            for (Long fileId : imageFileIds) {
                if (fileId != null && fileId > 0 && !cleaned.contains(fileId)) cleaned.add(fileId);
            }
        }
        if (cleaned.size() > 6) throw new BizException(422, "最多上传 6 张图片");
        for (Long fileId : cleaned) {
            com.bjfu.senzhi.entity.identify.FileInfo info = fileService.metadataMine(authorId, fileId);
            if (!"IMAGE".equals(info.getMediaType())) throw new BizException(422, "帖子图片只支持图像文件");
        }
        StringBuilder images = new StringBuilder();
        for (Long fileId : cleaned) {
            if (images.length() > 0) images.append(',');
            images.append(fileId);
        }
        com.bjfu.senzhi.entity.PostRevision revision = new com.bjfu.senzhi.entity.PostRevision();
        revision.setPostId(postId);
        revision.setTitle(t);
        revision.setContent(content);
        revision.setImageIds(images.length() == 0 ? null : images.toString());
        if (postRevisionMapper.findPending(postId) != null) {
            postRevisionMapper.updatePending(revision);
        } else {
            postRevisionMapper.insert(revision);
        }
        if ("PUBLISHED".equals(status)
                && postMapper.updateOwnedStatus(postId, authorId, "PUBLISHED", "REVISION_REVIEW") != 1) {
            throw new BizException(409, "帖子状态已变化，请刷新后重试");
        }
        history.record(BizHistoryService.OBJ_POST, postId, status, "REVISION_REVIEW", "USER", "提交修订");
        return post;
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<Long> pendingRevisionImageIds(Long postId) {
        com.bjfu.senzhi.entity.PostRevision revision = postRevisionMapper.findPending(postId);
        java.util.List<Long> ids = new java.util.ArrayList<Long>();
        if (revision == null || revision.getImageIds() == null || revision.getImageIds().trim().isEmpty()) {
            return ids;
        }
        for (String part : revision.getImageIds().split(",")) {
            try {
                long value = Long.parseLong(part.trim());
                if (value > 0) ids.add(value);
            } catch (NumberFormatException ignored) { }
        }
        return ids;
    }

    @Override
    @Transactional(readOnly = true)
    public Post ownedByAuthor(Long authorId, Long postId) {
        requireUser(authorId);
        requirePostId(postId);
        return requirePost(postMapper.selectOwnedById(postId, authorId));
    }

    @Override
    @Transactional(readOnly = true)
    public com.bjfu.senzhi.entity.PostRevision pendingRevision(Long postId) {
        return postId == null ? null : postRevisionMapper.findPending(postId);
    }

    /** 审核通过后把修订稿写回公开版本（含图片）。 */
    private void applyPendingRevision(Post post) {
        com.bjfu.senzhi.entity.PostRevision revision = postRevisionMapper.findPending(post.getId());
        if (revision == null) return;
        postMapper.applyRevision(post.getId(), revision.getTitle(), revision.getContent());
        java.util.List<Long> ids = new java.util.ArrayList<Long>();
        if (revision.getImageIds() != null && !revision.getImageIds().trim().isEmpty()) {
            for (String part : revision.getImageIds().split(",")) {
                try {
                    long value = Long.parseLong(part.trim());
                    if (value > 0) ids.add(value);
                } catch (NumberFormatException ignored) { }
            }
        }
        postImageMapper.deleteByPost(post.getId());
        int sort = 0;
        for (Long fileId : ids) postImageMapper.insert(post.getId(), fileId, post.getAuthorId(), sort++);
        postRevisionMapper.deletePending(post.getId());
    }

    /** 修订待审：通过则写回修订稿；驳回则保留原公开版本并通知作者。 */
    private Map<String, Object> reviewRevision(Long operatorId, Long postId, Post post, String result,
                                               String opinion, String reason) {
        if (!"PASS".equals(result) && !"REJECT".equals(result)) {
            throw new BizException(422, "修订只能通过或驳回");
        }
        if ("PASS".equals(result)) {
            applyPendingRevision(post);
            postMapper.setStatus(postId, "PUBLISHED");
        } else {
            if (reason == null || reason.trim().isEmpty()) {
                throw new BizException(422, "驳回修订请填写审核意见");
            }
            postRevisionMapper.markRejected(postId, reason, operatorId);
            postMapper.setStatus(postId, "PUBLISHED");
        }
        ContentReview review = new ContentReview(postId, operatorId, result, reason);
        if (postMapper.insertReview(review) != 1 || review.getId() == null) {
            throw new BizException(500, "审核记录保存失败");
        }
        history.record(BizHistoryService.OBJ_POST, postId, "REVISION_REVIEW",
                "PASS".equals(result) ? "PUBLISHED" : "PUBLISHED", "ADMIN", reason);
        if ("REJECT".equals(result)) {
            final String note = reason;
            final Long author = post.getAuthorId();
            notifyAfterCommit(author, postId, 1, note);
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", postId);
        response.put("status", "PUBLISHED");
        response.put("reviewId", review.getId());
        return response;
    }

    private Post requireEditable(Post candidate) {
        Post post = requirePost(candidate);
        if (!"DRAFT".equals(post.getStatus()) && !"REJECTED".equals(post.getStatus())) {
            throw new BizException(409, "只有草稿和退回修改的帖子可以编辑");
        }
        return post;
    }

    private Post requirePost(Post post) {
        if (post == null) {
            throw new BizException(404, "未找到可操作的帖子");
        }
        return post;
    }

    private void requireWritePermission(Long userId, String permission) {
        requireUser(userId);
        if (!roles.hasFuncForUpdate(userId, permission)) {
            throw new BizException(403, "没有执行此操作的权限");
        }
    }

    private void requirePermission(Long userId, String permission) {
        requireUser(userId);
        if (!roles.hasFunc(userId, permission)) {
            throw new BizException(403, "没有执行此操作的权限");
        }
    }

    private void requireUser(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BizException(401, "请先登录");
        }
    }

    private void requirePostId(Long postId) {
        if (postId == null || postId <= 0) {
            throw new BizException(422, "无效的帖子 ID");
        }
    }

    private String optionalValue(String domain, String value) {
        if (isBlank(value)) {
            return null;
        }
        if (!StatusDict.isValid(domain, value)) {
            throw new BizException(422, "无效的筛选条件");
        }
        return value;
    }

    private String keyword(String value) {
        if (isBlank(value)) {
            return null;
        }
        String term = value.trim();
        if (term.codePointCount(0, term.length()) > MAX_TITLE_CHARACTERS) {
            throw new BizException(422, "关键词最多 200 个字符");
        }
        return term;
    }

    private <T> PageResult<T> page(long total, PageQuery query, BiFunction<Long, Integer, List<T>> load) {
        PageQuery page = query == null ? new PageQuery() : new PageQuery(query.getPageNum(), query.getPageSize());
        long lastPage = total == 0 ? 1 : (total - 1) / page.getPageSize() + 1;
        page.setPageNum((int) Math.min(page.getPageNum(), lastPage));
        long offset = (page.getPageNum() - 1L) * page.getPageSize();
        return PageResult.of(total, page, load.apply(offset, page.getPageSize()));
    }

    private boolean isBlank(String value) {
        return value == null || value.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c));
    }
}
