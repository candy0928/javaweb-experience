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

// 帖子业务实现类：负责草稿、公开帖子、社区互动及内容审核。
@Service
public class PostServiceImpl implements PostService {
    private static final Logger LOG = LoggerFactory.getLogger(PostServiceImpl.class);
    // 标题字符数和正文 UTF-8 字节数上限。
    private static final int MAX_TITLE_CHARACTERS = 200;
    private static final int MAX_CONTENT_BYTES = 65_535;
    // 帖子、图片、修订稿的数据访问及公共业务服务。
    private final PostMapper postMapper;
    private final com.bjfu.senzhi.mapper.PostImageMapper postImageMapper;
    private final com.bjfu.senzhi.service.identify.IdentifyFileService fileService;
    private final com.bjfu.senzhi.mapper.PostRevisionMapper postRevisionMapper;
    private final BizHistoryService history;
    private final RoleService roles;
    private final NotifyService notifications;

    // 通过构造方法注入 Mapper 和公共服务。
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

    // 新建草稿的便捷入口，未指定帖子 ID。
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Long saveDraft(Long authorId, String category, String title, String content) {
        return saveDraft(authorId, null, category, title, content);
    }

    // 保存草稿并返回帖子 ID。
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Long saveDraft(Long authorId, Long postId, String category, String title, String content) {
        return saveEditable(authorId, postId, category, title, content).getId();
    }

    // 不传图片列表时，复用完整的保存方法。
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Post saveEditable(Long authorId, Long postId, String category, String title, String content) {
        return saveEditable(authorId, postId, category, title, content, null);
    }

    // 保存新建草稿或编辑已有草稿、退回帖。
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Post saveEditable(Long authorId, Long postId, String category, String title, String content,
                             java.util.List<Long> imageFileIds) {
        // 校验发帖权限和帖子分类。
        requireWritePermission(authorId, "POST");
        if (!StatusDict.isValid(StatusDict.POST_CATEGORY, category)) {
            throw new BizException(422, "请选择有效的帖子分类");
        }
        // 处理标题空格并检查标题、正文是否为空。
        String draftTitle = title == null ? null : title.trim();
        if (isBlank(draftTitle) || isBlank(content)) {
            throw new BizException(422, "标题和正文不能为空");
        }
        // 校验文本编码及标题、正文长度。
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

        // 新建实体，或锁定本人已有帖子并检查可编辑状态。
        if (postId != null) requirePostId(postId);
        Post draft = postId == null ? new Post() : requireEditable(postMapper.lockOwnedById(postId, authorId));
        draft.setAuthorId(authorId);
        draft.setCategory(category);
        draft.setTitle(draftTitle);
        draft.setContent(content);
        // 已有帖子：更新内容，按需替换图片。
        if (postId != null) {
            if (postMapper.updateDraft(draft) != 1) {
                throw new BizException(409, "帖子状态已变化，请刷新后重试");
            }
            if (imageFileIds != null) replaceImages(authorId, draft.getId(), imageFileIds);
            return draft;
        }
        // 新建帖子：初始化草稿状态并写入数据库。
        draft.setStatus("DRAFT");
        draft.setCreateBy(authorId);
        if (postMapper.insertDraft(draft) != 1 || draft.getId() == null) {
            throw new BizException(500, "草稿保存失败，请重试");
        }
        // 记录新建历史，按需保存图片关联。
        history.record(BizHistoryService.OBJ_POST, draft.getId(), null, "DRAFT", "USER", null);
        if (imageFileIds != null) replaceImages(authorId, draft.getId(), imageFileIds);
        return draft;
    }

    // 本人帖子分页查询：不限制状态和关键词。
    @Override
    @Transactional(readOnly = true)
    public PageResult<Post> pageOwned(Long authorId, PageQuery query) {
        return pageOwned(authorId, null, query);
    }

    // 本人帖子分页查询：仅传入状态条件。
    @Override
    @Transactional(readOnly = true)
    public PageResult<Post> pageOwned(Long authorId, String status, PageQuery query) {
        return pageOwned(authorId, status, null, query);
    }

    // 本人帖子分页查询：支持状态、关键词筛选。
    @Override
    @Transactional(readOnly = true)
    public PageResult<Post> pageOwned(Long authorId, String status, String keyword, PageQuery query) {
        // 检查用户 ID，并校验状态和关键词条件。
        requireUser(authorId);
        String filter = optionalValue(StatusDict.POST, status);
        String term = keyword(keyword);
        // 统计符合条件的总记录数，再查询当前页并封装分页结果。
        long total = postMapper.countOwned(authorId, filter, term);
        return page(total, query, (offset, limit) -> postMapper.selectOwnedPage(authorId, filter, term, offset, limit));
    }

    // 获取本人可编辑的帖子，退回帖额外查询退回意见。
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

    // 本人帖子提交审核。
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void submitDraft(Long authorId, Long postId) {
        requireWritePermission(authorId, "POST");
        requirePostId(postId);
        // 查询本人帖子并检查当前状态是否允许送审。
        Post post = requirePost(postMapper.selectOwnedById(postId, authorId));
        String original = post.getStatus();
        if (!("DRAFT".equals(original) || "REJECTED".equals(original) || "OFFLINE".equals(original))) {
            throw new BizException(409, "当前状态不能提交审核");
        }
        // 检查内容完整性，按原状态更新为待审核并记录历史。
        requireReviewableContent(post);
        if (postMapper.submitOwned(postId, authorId, original) != 1) {
            throw new BizException(409, "帖子状态已变化，请刷新后重试");
        }
        history.record(BizHistoryService.OBJ_POST, postId, original, "REVIEW", "USER", null);
    }

    // 单条草稿删除：复用公共删除逻辑并处理失败原因。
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

    // 批量删除草稿：校验选择数量后逐条处理。
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public DeleteResult batchDeleteDrafts(Long authorId, List<Long> ids) {
        requireWritePermission(authorId, "POST");
        if (ids == null || ids.isEmpty() || ids.size() > 200 || ids.contains(null)) {
            throw new BizException(422, "请选择 1 至 200 条有效记录");
        }
        return BatchDeleteRunner.run(ids, id -> deleteOwnedDraft(authorId, id));
    }

    // 公共删除逻辑：检查归属、状态和关联记录，返回失败原因或 null。
    private String deleteOwnedDraft(Long authorId, Long id) {
        if (id <= 0) return "无效的帖子 ID";
        Post post = postMapper.lockOwnedById(id, authorId);
        if (post == null) return "记录不存在或已删除";
        if ("PUBLISHED".equals(post.getStatus())) return "已发布的帖子不能删除，请先下架";
        if (!"DRAFT".equals(post.getStatus())) return "仅可删除草稿";
        if (postMapper.hasDraftRelations(id)) return "草稿已有互动、举报或审核记录，不能删除";
        return postMapper.deleteDraft(id, authorId) == 1 ? null : "草稿状态已变化，请刷新后重试";
    }

    // 管理员将已下架的帖子重新送审。
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void sendOfflineToReview(Long operatorId, Long postId) {
        requireWritePermission(operatorId, "CONTENT_AUDIT");
        requirePostId(postId);
        // 锁定帖子并确认当前为下架状态。
        Post post = requirePost(postMapper.lockForReview(postId));
        if (!"OFFLINE".equals(post.getStatus())) {
            throw new BizException(409, "只有已下架的帖子可以重新送审");
        }
        // 检查内容、执行状态更新并记录业务历史。
        requireReviewableContent(post);
        if (postMapper.sendOfflineToReview(postId, operatorId) != 1) {
            throw new BizException(409, "帖子状态已变化，请刷新后重试");
        }
        history.record(BizHistoryService.OBJ_POST, postId, "OFFLINE", "REVIEW", "ADMIN", null);
    }

    // 公开帖子分页查询：支持分类和关键词筛选。
    @Override
    @Transactional(readOnly = true)
    public PageResult<PublicPost> pagePublished(String category, String keyword, PageQuery query) {
        // 校验分类条件，空白分类表示不限制分类
        String filter = optionalValue(StatusDict.POST_CATEGORY, category);
        // 处理关键词，去除首尾空格并校验长度
        String term = keyword(keyword);
        // 统计符合条件的帖子总数，并执行分页查询
        PageResult<PublicPost> page = page(postMapper.countPublished(filter, term), query,
                (offset, limit) -> postMapper.selectPublishedPage(filter, term, offset, limit));
        // 补充当前页帖子的点赞、评论等互动统计。
        fillInteractionCounts(page.getList());
        return page;
    }

    // 按 ID 查询公开帖子，并补充互动统计。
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

    // 查询公开帖子详情，封装评论分页及访问者的点赞状态。
    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PublicPostDetail getPublishedDetail(Long postId, Long viewerId, PageQuery comments) {
        PublicPost post = getPublished(postId);
        // 根据评论总数查询当前页的公开评论。
        PageResult<PublicPostComment> page = page(post.getCommentCount(), comments,
                (offset, limit) -> postMapper.selectPublicComments(postId, offset, limit));
        // 已登录且点赞记录未删除时，判定为已点赞。
        boolean liked = viewerId != null && Integer.valueOf(0).equals(postMapper.selectLikeDeleted(postId, viewerId));
        return new PublicPostDetail(post, page, liked);
    }

    // 发表评论：检查互动权限、内容、帖子状态及评论频率。
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void comment(Long userId, Long postId, String content) {
        requireInteractionPermission(userId);
        // 去除首尾空格，校验评论字符数。
        String text = content == null ? "" : content.trim();
        if (isBlank(text) || text.codePointCount(0, text.length()) > 1000) {
            throw new BizException(422, "评论须填写 1–1000 个字符");
        }
        requirePostId(postId);
        // 公共权限已锁住账号，此处复查启用状态。
        if (postMapper.lockCommentAuthor(userId) == null) {
            throw new BizException(401, "登录账号不可用");
        }
        // 确认帖子仍为已发布状态，并检查是否频繁评论。
        requirePublishedForInteraction(postId);
        if (postMapper.hasRecentComment(userId)) {
            throw new BizException(429, "评论过于频繁，请稍后再试");
        }
        // 写入评论，检查 SQL 影响行数。
        if (postMapper.insertComment(postId, userId, text) != 1) {
            throw new BizException(409, "评论发布失败，请重试");
        }
    }

    // 点赞或取消点赞：按目标状态新增或更新点赞记录。
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PostLikeResult setLiked(Long userId, Long postId, boolean liked) {
        requireInteractionPermission(userId);
        requirePublishedForInteraction(postId);
        // 查询原点赞记录，确定目标逻辑删除标记（0 为点赞，1 为取消）。
        Integer previous = postMapper.selectLikeDeleted(postId, userId);
        int target = liked ? 0 : 1;
        // 无历史记录时按需新增；已有记录时仅在状态变化时更新。
        if (previous == null) {
            if (liked && postMapper.insertLike(postId, userId) != 1) {
                throw new BizException(409, "点赞失败，请重试");
            }
        } else if (previous != target && postMapper.updateLikeDeleted(postId, userId, target) != 1) {
            throw new BizException(409, "点赞状态已变化，请重试");
        }
        // 返回目标点赞状态及最新有效点赞总数。
        return new PostLikeResult(liked, postMapper.countActiveLikes(postId));
    }

    private void requireInteractionPermission(Long userId) {
        // POST = 参与社区互动（发帖/评论/点赞），不是 HTTP 请求方法。
        requireWritePermission(userId, "POST");
    }

    // 锁定帖子，确保互动操作只针对已发布帖子。
    private void requirePublishedForInteraction(Long postId) {
        requirePostId(postId);
        // 与审核下架及举报处理共用帖子行锁。
        Post post = postMapper.lockForReview(postId);
        if (post == null || !"PUBLISHED".equals(post.getStatus())) {
            throw new BizException(404, "未找到已发布的帖子");
        }
    }

    // 批量填充公开帖子的互动统计，避免逐条查询。
    private void fillInteractionCounts(List<PublicPost> posts) {
        if (posts.isEmpty()) {
            return;
        }
        //提取当前页所有帖子的 ID
        List<Long> ids = posts.stream().map(PublicPost::getId).collect(Collectors.toList());
        //调用 Mapper，批量查询这些帖子的互动统计数据
        Map<Long, PostInteractionCounts> counts = postMapper.selectInteractionCounts(ids).stream()
                .collect(Collectors.toMap(PostInteractionCounts::getPostId, Function.identity()));
        // 按帖子 ID 将统计结果写入对应帖子对象。
        for (PublicPost post : posts) {
            post.setInteractionCounts(counts.get(post.getId()));
        }
    }

    // 管理员分页查询审核列表，未指定状态时默认待审核。
    @Override
    @Transactional(readOnly = true)
    public PageResult<Post> pageReviewQueue(Long operatorId, String status, String category, String keyword,
                                            PageQuery query) {
        // 校验内容审核权限及各项筛选条件。
        requirePermission(operatorId, "CONTENT_AUDIT");
        String requested = optionalValue(StatusDict.POST, status);
        String state = requested == null ? "REVIEW" : requested;
        String filter = optionalValue(StatusDict.POST_CATEGORY, category);
        String term = keyword(keyword);
        return page(postMapper.countReviewQueue(state, filter, term), query,
                (offset, limit) -> postMapper.selectReviewQueue(state, filter, term, offset, limit));
    }

    // 管理员查看待操作帖子的审核详情。
    @Override
    @Transactional(readOnly = true)
    public Post getForReview(Long operatorId, Long postId) {
        requirePermission(operatorId, "CONTENT_AUDIT");
        requirePostId(postId);
        return requirePost(postMapper.selectForReview(postId));
    }

    // 管理员审核帖子：通过、退回、下架或处理修订稿。
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Map<String, Object> review(Long operatorId, Long postId, String result, String opinion) {
        // 校验审核权限、帖子 ID 和审核结果。
        requireWritePermission(operatorId, "CONTENT_AUDIT");
        requirePostId(postId);
        if (!StatusDict.isValid(StatusDict.REVIEW_RESULT, result)) {
            throw new BizException(422, "请选择有效的审核结果");
        }
        // 校验审核意见并锁定帖子；修订待审走独立审核流程。
        String reason = reviewOpinion(opinion);
        Post locked = requirePost(postMapper.lockForReview(postId));
        if ("REVISION_REVIEW".equals(locked.getStatus())) {
            return reviewRevision(operatorId, postId, locked, result, opinion, reason);
        }
        // 根据审核结果确定要求的原状态及目标状态。
        boolean offline = "OFFLINE".equals(result);
        boolean rejected = "REJECT".equals(result);
        String expected = offline ? "PUBLISHED" : "REVIEW";
        String newStatus = offline ? "OFFLINE" : rejected ? "REJECTED" : "PUBLISHED";

        // 确认原状态符合操作要求，防止非法状态流转。
        Post post = locked;
        if (!expected.equals(post.getStatus())) {
            throw new BizException(409, "当前帖子状态不能执行该审核操作");
        }
        // 非下架操作需检查内容完整性，再更新帖子状态。
        if (!offline) {
            requireReviewableContent(post);
        }
        if (postMapper.finishReview(postId, operatorId, expected, newStatus, reason) != 1) {
            throw new BizException(409, "帖子状态已变化，请刷新后重试");
        }
        // 保存审核记录并记录状态变更历史。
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
        // 封装审核结果，返回帖子 ID、状态和审核记录 ID。
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", postId);
        response.put("status", newStatus);
        response.put("reviewId", review.getId());
        return response;
    }

    // 检查待审核帖子的分类、标题及正文是否完整。
    private void requireReviewableContent(Post post) {
        if (!StatusDict.isValid(StatusDict.POST_CATEGORY, post.getCategory())
                || isBlank(post.getTitle()) || isBlank(post.getContent())) {
            throw new BizException(409, "帖子内容不完整");
        }
    }

    // 处理审核意见，校验非空、字符数和编码。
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

    // 事务提交成功后发送退回通知，避免回滚时误发。
    private void notifyAfterCommit(Long authorId, Long postId, int round, String reason) {
        // 按帖子 ID 和退回轮次构造通知业务键。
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
        // 过滤无效和重复图片 ID，保留原有顺序。
        java.util.List<Long> cleaned = new java.util.ArrayList<Long>();
        for (Long fileId : imageFileIds) {
            if (fileId != null && fileId > 0 && !cleaned.contains(fileId)) cleaned.add(fileId);
        }
        // 校验图片数量、文件归属及媒体类型。
        if (cleaned.size() > 6) throw new BizException(422, "最多上传 6 张图片");
        for (Long fileId : cleaned) {
            com.bjfu.senzhi.entity.identify.FileInfo info = fileService.metadataMine(authorId, fileId);
            if (!"IMAGE".equals(info.getMediaType())) throw new BizException(422, "帖子图片只支持图像文件");
        }
        // 删除旧图片关联，再按顺序建立新关联。
        postImageMapper.deleteByPost(postId);
        int sort = 0;
        for (Long fileId : cleaned) postImageMapper.insert(postId, fileId, authorId, sort++);
    }

    // 查询帖子关联的图片文件 ID 列表。
    @Override
    @Transactional(readOnly = true)
    public java.util.List<Long> imageFileIds(Long postId) {
        return postId == null ? java.util.Collections.<Long>emptyList() : postImageMapper.listFileIds(postId);
    }

    // 查询指定帖子图片的上传者 ID。
    @Override
    @Transactional(readOnly = true)
    public Long imageUploader(Long postId, Long fileId) {
        return postImageMapper.uploaderOf(postId, fileId);
    }

    // 保存已发布帖子的修订稿，不直接覆盖公开内容。
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Post saveRevision(Long authorId, Long postId, String category, String title, String content,
                             java.util.List<Long> imageFileIds) {
        // 校验发帖权限、帖子 ID 和修订内容长度。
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
        // 锁定本人帖子，仅允许已发布或修订待审状态。
        Post post = requirePost(postMapper.lockOwnedById(postId, authorId));
        String status = post.getStatus();
        if (!"PUBLISHED".equals(status) && !"REVISION_REVIEW".equals(status)) {
            throw new BizException(409, "只有已发布的帖子可以提交修改");
        }
        // 清理图片 ID，校验数量、归属和类型。
        com.bjfu.senzhi.entity.PostRevision pending = postRevisionMapper.findPending(postId);
        if (imageFileIds == null) {
            imageFileIds = pending == null ? imageFileIds(postId) : pending.imageFileIds();
        }
        java.util.List<Long> cleaned = new java.util.ArrayList<Long>();
        for (Long fileId : imageFileIds) {
            if (fileId != null && fileId > 0 && !cleaned.contains(fileId)) cleaned.add(fileId);
        }
        if (cleaned.size() > 6) throw new BizException(422, "最多上传 6 张图片");
        for (Long fileId : cleaned) {
            com.bjfu.senzhi.entity.identify.FileInfo info = fileService.metadataMine(authorId, fileId);
            if (!"IMAGE".equals(info.getMediaType())) throw new BizException(422, "帖子图片只支持图像文件");
        }
        // 将图片 ID 拼接成逗号分隔的字符串，供修订稿保存。
        StringBuilder images = new StringBuilder();
        for (Long fileId : cleaned) {
            if (images.length() > 0) images.append(',');
            images.append(fileId);
        }
        // 封装修订稿数据，已有待审稿则更新，否则新增。
        com.bjfu.senzhi.entity.PostRevision revision = new com.bjfu.senzhi.entity.PostRevision();
        revision.setPostId(postId);
        revision.setTitle(t);
        revision.setContent(content);
        revision.setImageIds(images.length() == 0 ? null : images.toString());
        if (pending != null) {
            postRevisionMapper.updatePending(revision);
        } else {
            postRevisionMapper.insert(revision);
        }
        // 首次提交修订时切换到修订待审状态。
        if ("PUBLISHED".equals(status)
                && postMapper.updateOwnedStatus(postId, authorId, "PUBLISHED", "REVISION_REVIEW") != 1) {
            throw new BizException(409, "帖子状态已变化，请刷新后重试");
        }
        // 记录修订历史，返回原帖子对象。
        history.record(BizHistoryService.OBJ_POST, postId, status, "REVISION_REVIEW", "USER", "提交修订");
        return post;
    }

    // 读取待审修订稿中的图片 ID 列表。
    @Override
    @Transactional(readOnly = true)
    public java.util.List<Long> pendingRevisionImageIds(Long postId) {
        com.bjfu.senzhi.entity.PostRevision revision = postRevisionMapper.findPending(postId);
        return revision == null ? java.util.Collections.emptyList() : revision.imageFileIds();
    }

    // 根据作者 ID 和帖子 ID 查询本人帖子。
    @Override
    @Transactional(readOnly = true)
    public Post ownedByAuthor(Long authorId, Long postId) {
        requireUser(authorId);
        requirePostId(postId);
        return requirePost(postMapper.selectOwnedById(postId, authorId));
    }

    // 查询指定帖子的待审修订稿。
    @Override
    @Transactional(readOnly = true)
    public com.bjfu.senzhi.entity.PostRevision pendingRevision(Long postId) {
        return postId == null ? null : postRevisionMapper.findPending(postId);
    }

    /** 审核通过后把修订稿写回公开版本（含图片）。 */
    private void applyPendingRevision(Post post) {
        com.bjfu.senzhi.entity.PostRevision revision = postRevisionMapper.findPending(post.getId());
        if (revision == null) return;
        // 将修订后的标题和正文写回帖子。
        postMapper.applyRevision(post.getId(), revision.getTitle(), revision.getContent());
        // 解析修订稿保存的图片 ID。
        java.util.List<Long> ids = revision.imageFileIds();
        // 替换原图片关联并移除待审修订稿。
        postImageMapper.deleteByPost(post.getId());
        int sort = 0;
        for (Long fileId : ids) postImageMapper.insert(post.getId(), fileId, post.getAuthorId(), sort++);
        postRevisionMapper.deletePending(post.getId());
    }

    /** 修订待审：通过则写回修订稿；驳回则保留原公开版本并通知作者。 */
    private Map<String, Object> reviewRevision(Long operatorId, Long postId, Post post, String result,
                                               String opinion, String reason) {
        // 修订审核只接受通过或驳回两种结果。
        if (!"PASS".equals(result) && !"REJECT".equals(result)) {
            throw new BizException(422, "修订只能通过或驳回");
        }
        // 通过时应用修订稿；驳回时保留原内容并恢复发布状态。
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
        // 保存修订审核记录及业务历史。
        ContentReview review = new ContentReview(postId, operatorId, result, reason);
        if (postMapper.insertReview(review) != 1 || review.getId() == null) {
            throw new BizException(500, "审核记录保存失败");
        }
        history.record(BizHistoryService.OBJ_POST, postId, "REVISION_REVIEW",
                "PASS".equals(result) ? "PUBLISHED" : "PUBLISHED", "ADMIN", reason);
        // 修订被驳回时，事务提交后通知作者。
        if ("REJECT".equals(result)) {
            final String note = reason;
            final Long author = post.getAuthorId();
            notifyAfterCommit(author, postId, 1, note);
        }
        // 封装修订审核结果。
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", postId);
        response.put("status", "PUBLISHED");
        response.put("reviewId", review.getId());
        return response;
    }

    // 检查帖子是否存在且处于草稿或退回修改状态。
    private Post requireEditable(Post candidate) {
        Post post = requirePost(candidate);
        if (!"DRAFT".equals(post.getStatus()) && !"REJECTED".equals(post.getStatus())) {
            throw new BizException(409, "只有草稿和退回修改的帖子可以编辑");
        }
        return post;
    }

    // 检查帖子是否存在，不存在则抛出业务异常。
    private Post requirePost(Post post) {
        if (post == null) {
            throw new BizException(404, "未找到可操作的帖子");
        }
        return post;
    }

    // 写操作权限校验，使用带锁的公共权限检查。
    private void requireWritePermission(Long userId, String permission) {
        requireUser(userId);
        if (!roles.hasFuncForUpdate(userId, permission)) {
            throw new BizException(403, "没有执行此操作的权限");
        }
    }

    // 普通权限校验，用于查询等操作。
    private void requirePermission(Long userId, String permission) {
        requireUser(userId);
        if (!roles.hasFunc(userId, permission)) {
            throw new BizException(403, "没有执行此操作的权限");
        }
    }

    // 校验用户 ID 非空且为正数，作为登录身份的基础检查。
    private void requireUser(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BizException(401, "请先登录");
        }
    }

    // 校验帖子 ID 非空且为正数。
    private void requirePostId(Long postId) {
        if (postId == null || postId <= 0) {
            throw new BizException(422, "无效的帖子 ID");
        }
    }

    // 校验可选字典筛选值：空白表示不筛选，非空必须合法。
    private String optionalValue(String domain, String value) {
        if (isBlank(value)) {
            return null;
        }
        if (!StatusDict.isValid(domain, value)) {
            throw new BizException(422, "无效的筛选条件");
        }
        return value;
    }

    // 处理可选关键词：空白转 null，去除首尾空格并限制长度。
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

    // 通用分页查询方法
    private <T> PageResult<T> page(long total, PageQuery query, BiFunction<Long, Integer, List<T>> load) {
        // 初始化并校验分页条件
        PageQuery page = query == null ? new PageQuery() : new PageQuery(query.getPageNum(), query.getPageSize());
        // 计算最大页码，修正超出范围的页码
        long lastPage = total == 0 ? 1 : (total - 1) / page.getPageSize() + 1;
        page.setPageNum((int) Math.min(page.getPageNum(), lastPage));
        // 计算分页查询偏移量
        long offset = (page.getPageNum() - 1L) * page.getPageSize();
        // 执行数据库查询并封装分页结果
        return PageResult.of(total, page, load.apply(offset, page.getPageSize()));
    }

    // 判断字符串是否为空或仅由空白字符组成。
    private boolean isBlank(String value) {
        return value == null || value.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c));
    }
}
