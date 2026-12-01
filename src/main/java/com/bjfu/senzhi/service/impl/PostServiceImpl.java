package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.Post;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.PostMapper;
import com.bjfu.senzhi.service.BizHistoryService;
import com.bjfu.senzhi.service.PostService;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.nio.charset.CharsetEncoder;

@Service
public class PostServiceImpl implements PostService {

    private static final int MAX_TITLE_CHARACTERS = 200;
    private static final int MAX_CONTENT_BYTES = 65_535;

    private final PostMapper postMapper;
    private final BizHistoryService bizHistoryService;

    @Autowired
    public PostServiceImpl(PostMapper postMapper, @Nullable BizHistoryService bizHistoryService) {
        this.postMapper = postMapper;
        this.bizHistoryService = bizHistoryService;
    }

    @Override
    @Transactional
    public Long saveDraft(Long authorId, String category, String title, String content) {
        requireUser(authorId);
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

        Post post = new Post();
        post.setAuthorId(authorId);
        post.setCategory(category);
        post.setTitle(draftTitle);
        post.setContent(content);
        post.setStatus("DRAFT");
        post.setCreateBy(authorId);
        if (postMapper.insertDraft(post) != 1 || post.getId() == null) {
            throw new BizException(500, "草稿保存失败，请重试");
        }
        return post.getId();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Post> pageOwned(Long authorId, PageQuery query) {
        requireUser(authorId);
        PageQuery page = query == null ? new PageQuery() : new PageQuery(query.getPageNum(), query.getPageSize());
        long total = postMapper.countOwned(authorId);
        long lastPage = total == 0 ? 1 : (total - 1) / page.getPageSize() + 1;
        page.setPageNum((int) Math.min(page.getPageNum(), lastPage));
        long offset = (page.getPageNum() - 1L) * page.getPageSize();
        return PageResult.of(total, page, postMapper.selectOwnedPage(authorId, offset, page.getPageSize()));
    }

    @Override
    @Transactional
    public void submitDraft(Long authorId, Long postId) {
        requireUser(authorId);
        if (postId == null || postId <= 0) {
            throw new BizException(422, "无效的帖子 ID");
        }
        Post post = postMapper.selectOwnedById(postId, authorId);
        if (post == null) {
            throw new BizException(404, "未找到可操作的帖子");
        }
        if (!"DRAFT".equals(post.getStatus())) {
            throw new BizException(409, "只有草稿可以提交审核");
        }
        // 公共实现同步前保留草稿功能，提审必须等待历史服务就绪。
        if (bizHistoryService == null) {
            throw new BizException(500, "公共业务历史服务未就绪，暂不能提交审核");
        }
        if (postMapper.submitDraft(postId, authorId) != 1) {
            throw new BizException(409, "帖子状态已变化，请刷新后重试");
        }
        bizHistoryService.record("POST", postId, "DRAFT", "REVIEW", "USER", null);
    }

    private void requireUser(Long authorId) {
        if (authorId == null || authorId <= 0) {
            throw new BizException(401, "请先登录");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c));
    }
}
