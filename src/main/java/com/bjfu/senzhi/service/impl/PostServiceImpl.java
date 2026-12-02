package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.PublicPost;
import com.bjfu.senzhi.entity.ContentReview;
import com.bjfu.senzhi.entity.Post;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.PostMapper;
import com.bjfu.senzhi.service.BizHistoryService;
import com.bjfu.senzhi.service.NotifyService;
import com.bjfu.senzhi.service.PostService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.StatusDict;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationAdapter;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.CharsetEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

@Service
public class PostServiceImpl implements PostService {
    private static final Logger LOG = LoggerFactory.getLogger(PostServiceImpl.class);
    private static final int MAX_TITLE_CHARACTERS = 200;
    private static final int MAX_CONTENT_BYTES = 65_535;
    private final PostMapper postMapper;
    private final BizHistoryService history;
    private final RoleService roles;
    private final NotifyService notifications;

    public PostServiceImpl(PostMapper postMapper, BizHistoryService history, RoleService roles,
                           NotifyService notifications) {
        this.postMapper = postMapper;
        this.history = history;
        this.roles = roles;
        this.notifications = notifications;
    }

    @Override
    @Transactional
    public Long saveDraft(Long authorId, String category, String title, String content) {
        return saveDraft(authorId, null, category, title, content);
    }

    @Override
    @Transactional
    public Long saveDraft(Long authorId, Long postId, String category, String title, String content) {
        requirePermission(authorId, "POST");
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

        Post draft = postId == null ? new Post() : requireOwnedDraft(authorId, postId);
        draft.setAuthorId(authorId);
        draft.setCategory(category);
        draft.setTitle(draftTitle);
        draft.setContent(content);
        if (postId != null) {
            if (postMapper.updateDraft(draft) != 1) {
                throw new BizException(409, "帖子状态已变化，请刷新后重试");
            }
            return postId;
        }
        draft.setStatus("DRAFT");
        draft.setCreateBy(authorId);
        if (postMapper.insertDraft(draft) != 1 || draft.getId() == null) {
            throw new BizException(500, "草稿保存失败，请重试");
        }
        history.record(BizHistoryService.OBJ_POST, draft.getId(), null, "DRAFT", "USER", null);
        return draft.getId();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Post> pageOwned(Long authorId, PageQuery query) {
        return pageOwned(authorId, null, query);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Post> pageOwned(Long authorId, String status, PageQuery query) {
        requireUser(authorId);
        String filter = optionalValue(StatusDict.POST, status);
        long total = postMapper.countOwned(authorId, filter);
        return page(total, query, (offset, limit) -> postMapper.selectOwnedPage(authorId, filter, offset, limit));
    }

    @Override
    @Transactional(readOnly = true)
    public Post getOwnedDraft(Long authorId, Long postId) {
        requirePermission(authorId, "POST");
        return requireOwnedDraft(authorId, postId);
    }

    @Override
    @Transactional
    public void submitDraft(Long authorId, Long postId) {
        requirePermission(authorId, "POST");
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
    @Transactional
    public void deleteDraft(Long authorId, Long postId) {
        requirePermission(authorId, "POST");
        requireOwnedDraft(authorId, postId);
        if (postMapper.deleteDraft(postId, authorId) != 1) {
            throw new BizException(409, "草稿状态已变化，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void sendOfflineToReview(Long operatorId, Long postId) {
        requirePermission(operatorId, "CONTENT_AUDIT");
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
        return page(postMapper.countPublished(filter, term), query,
                (offset, limit) -> postMapper.selectPublishedPage(filter, term, offset, limit));
    }

    @Override
    @Transactional(readOnly = true)
    public PublicPost getPublished(Long postId) {
        requirePostId(postId);
        PublicPost post = postMapper.selectPublishedById(postId);
        if (post == null) {
            throw new BizException(404, "未找到已发布的帖子");
        }
        return post;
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
    @Transactional
    public Map<String, Object> review(Long operatorId, Long postId, String result, String opinion) {
        requirePermission(operatorId, "CONTENT_AUDIT");
        requirePostId(postId);
        if (!StatusDict.isValid(StatusDict.REVIEW_RESULT, result)) {
            throw new BizException(422, "请选择有效的审核结果");
        }
        String reason = reviewOpinion(opinion);
        boolean offline = "OFFLINE".equals(result);
        boolean rejected = "REJECT".equals(result);
        String expected = offline ? "PUBLISHED" : "REVIEW";
        String newStatus = offline ? "OFFLINE" : rejected ? "REJECTED" : "PUBLISHED";

        Post post = requirePost(postMapper.lockForReview(postId));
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

    private Post requireOwnedDraft(Long authorId, Long postId) {
        requirePostId(postId);
        Post post = requirePost(postMapper.selectOwnedById(postId, authorId));
        if (!"DRAFT".equals(post.getStatus())) {
            throw new BizException(409, "只有草稿可以编辑或提交审核");
        }
        return post;
    }

    private Post requirePost(Post post) {
        if (post == null) {
            throw new BizException(404, "未找到可操作的帖子");
        }
        return post;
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
