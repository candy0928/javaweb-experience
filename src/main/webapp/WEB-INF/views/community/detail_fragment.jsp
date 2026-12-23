<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<jsp:include page="community_styles.jsp"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<article class="sz-panel community-detail" data-master-fragment>
    <c:url var="back" value="/community/posts">
        <c:forEach items="${listFilters}" var="filter">
            <c:param name="${filter.key}" value="${filter.value}"/>
        </c:forEach>
        <c:param name="pageNum" value="${listPageNum}"/>
        <c:param name="pageSize" value="${listPageSize}"/>
    </c:url>
    <a class="sz-button community-return-button" data-md-back href="<c:out value='${back}'/>">返回社区帖子</a>
    <c:if test="${not empty notice}"><p role="status"><c:out value="${notice}"/></p></c:if>
    <header class="community-detail-header">
        <span class="sz-badge sz-badge-success"><c:out value="${post.categoryLabel}"/></span>
        <h1><c:out value="${post.title}"/></h1>
        <p class="community-meta"><span><c:out value="${post.authorName}" default="社区用户"/></span>
            <span><fmt:formatDate value="${post.publishTime}" pattern="yyyy-MM-dd HH:mm"/></span></p>
    </header>
    <c:if test="${not empty postImages}">
        <div class="sz-post-image-grid sz-post-image-gallery">
            <c:forEach items="${postImages}" var="fid">
                <figure class="sz-post-image-item">
                    <img src="${ctx}/community/post/${post.id}/image/${fid}" alt="帖子图片" loading="lazy">
                </figure>
            </c:forEach>
        </div>
    </c:if>
    <div class="community-prose community-post-body"><c:out value="${post.content}"/></div>
    <div class="community-post-actions">
    <div class="community-actions">
    <p>点赞 <span data-community-like-count><c:out value="${post.likeCount}"/></span></p>
    <c:choose>
        <c:when test="${canInteract}">
            <c:url var="likeUrl" value="/api/post/${post.id}/like"/>
            <form method="post" action="<c:out value='${likeUrl}'/>" data-community-action="like">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="liked" value="${not liked}">
                <button class="sz-button" type="submit"><c:out value="${liked ? '取消点赞' : '点赞'}"/></button>
                <p role="status"></p>
            </form>
        </c:when>
        <c:otherwise>
            <%-- 游客：按钮可见但锁住，点击弹登录 --%>
            <button class="sz-button sz-button-locked" type="button" data-auth-open="login"
                    aria-disabled="true" title="登录后可点赞">点赞</button>
            <span class="sz-locked-hint">登录后可点赞</span>
        </c:otherwise>
    </c:choose>
    </div>
    <c:if test="${canReport}">
        <c:url var="report" value="/community/posts/${post.id}/report"/>
        <details class="community-report">
        <summary>举报帖子</summary>
        <form class="community-form" method="post" action="<c:out value='${report}'/>">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <label for="report-reason">举报原因</label>
            <textarea class="sz-field" id="report-reason" name="reason" rows="3" maxlength="500" required></textarea>
            <button class="sz-button" type="submit">提交举报</button>
        </form>
        </details>
    </c:if>
    </div>
    <section id="post-comments" class="community-comments-section" aria-label="帖子评论">
        <h2>评论（<c:out value="${comments.total}"/>）</h2>
        <c:if test="${empty comments.list}"><p class="sz-state sz-state-empty">暂无评论</p></c:if>
        <c:forEach items="${comments.list}" var="comment">
            <article class="community-comment">
                <p class="community-meta"><strong><c:out value="${comment.authorName}" default="社区用户"/></strong>
                    <span><fmt:formatDate value="${comment.createTime}" pattern="yyyy-MM-dd HH:mm"/></span></p>
                <p class="community-prose"><c:out value="${comment.content}"/></p>
            </article>
        </c:forEach>
        <c:if test="${comments.totalPages gt 1}">
            <nav class="sz-pager" aria-label="评论分页">
                <c:if test="${comments.hasPrev}">
                    <c:url var="prevCommentPage" value="/community/posts/${post.id}">
                        <c:param name="commentPageNum" value="${comments.pageNum - 1}"/>
                        <c:param name="commentPageSize" value="${comments.pageSize}"/>
                    </c:url>
                    <a href="<c:out value='${prevCommentPage}'/>#post-comments">上一页</a>
                </c:if>
                <span>第 <c:out value="${comments.pageNum}"/> / <c:out value="${comments.totalPages}"/> 页</span>
                <c:if test="${comments.hasNext}">
                    <c:url var="nextCommentPage" value="/community/posts/${post.id}">
                        <c:param name="commentPageNum" value="${comments.pageNum + 1}"/>
                        <c:param name="commentPageSize" value="${comments.pageSize}"/>
                    </c:url>
                    <a href="<c:out value='${nextCommentPage}'/>#post-comments">下一页</a>
                </c:if>
            </nav>
        </c:if>
        <c:choose>
            <c:when test="${canInteract}">
                <c:url var="commentUrl" value="/api/post/${post.id}/comment"/>
                <form class="community-form" method="post" action="<c:out value='${commentUrl}'/>" data-community-action="comment">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <label for="post-comment-content">发表评论（最多 1000 字符）</label>
                    <textarea class="sz-field" id="post-comment-content" name="content" rows="3" maxlength="2000" required></textarea>
                    <button class="sz-button sz-button-primary" type="submit">发表评论</button>
                    <p role="status"></p>
                </form>
            </c:when>
            <c:otherwise>
                <%-- 游客：评论框可见但置灰锁住 --%>
                <div class="community-form sz-guest-locked">
                    <label for="post-comment-content-guest">发表评论（最多 1000 字符）</label>
                    <textarea class="sz-field" id="post-comment-content-guest" rows="3"
                              placeholder="登录后可发表评论" disabled aria-disabled="true"></textarea>
                    <div class="sz-guest-locked-actions">
                        <button class="sz-button sz-button-primary" type="button" data-auth-open="login">登录后发表评论</button>
                        <span class="sz-locked-hint">登录后即可点赞、评论与举报</span>
                    </div>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</article>
