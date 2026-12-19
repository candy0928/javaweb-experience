<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<jsp:include page="community_styles.jsp"/>
<section class="sz-panel community-moderation">

    <%-- 返回审核列表 --%>
    <c:url var="back" value="/admin/community/post/list"/>
    <a class="sz-button" href="<c:out value='${back}'/>">返回审核列表</a>

    <%-- 展示帖子基本信息 --%>
    <header class="community-moderation-header">
        <h1><c:out value="${post.title}"/></h1>
        <p class="community-meta"><span class="sz-badge"><c:out value="${post.categoryLabel}"/></span>
            <span class="sz-badge sz-badge-success"><c:out value="${post.statusLabel}"/></span>
            <span>作者 ID <c:out value="${post.authorId}"/></span></p>
    </header>

    <section class="community-review-section">
        <h2>帖子正文</h2>

        <%-- 展示原帖图片及正文 --%>
        <c:if test="${not empty postImages}">
            <div class="sz-post-image-grid sz-post-image-gallery">
                <c:forEach items="${postImages}" var="fid">
                    <figure class="sz-post-image-item">
                        <img src="${ctx}/community/post/${post.id}/image/${fid}" alt="帖子图片" loading="lazy">
                    </figure>
                </c:forEach>
            </div>
        </c:if>
        <div class="community-prose"><c:out value="${post.content}"/></div>

        <%-- 存在待审修订稿时，额外展示修订标题、正文和图片 --%>
        <c:if test="${not empty pendingRevision}">
            <div class="sz-panel" style="background:var(--color-soft);margin-top:14px">
                <h2>拟修改内容（待审核）</h2>
                <p><strong>新标题：</strong><c:out value="${pendingRevision.title}"/></p>
                <p style="white-space:pre-wrap;line-height:1.9"><c:out value="${pendingRevision.content}"/></p>
                <c:if test="${not empty pendingRevisionImageIds}">
                    <div class="sz-post-image-grid">
                        <c:forEach items="${pendingRevisionImageIds}" var="fid">
                            <figure class="sz-post-image-item"><img src="${ctx}/community/post/${post.id}/image/${fid}" alt="修订图片"></figure>
                        </c:forEach>
                    </div>
                </c:if>
                <p class="m2-muted">通过后替换公开版本；驳回则保留原版本。</p>
            </div>
        </c:if>
    </section>

    <%-- 展示最近一次审核意见 --%>
    <c:if test="${not empty post.reviewOpinion}">
        <section class="community-review-section">
            <h2>最近审核意见</h2>
            <div class="community-prose"><c:out value="${post.reviewOpinion}"/></div>
        </section>
    </c:if>

    <%-- 待审核、修订待审、已发布状态允许提交审核操作 --%>
    <c:if test="${post.status eq 'REVIEW' or post.status eq 'REVISION_REVIEW' or post.status eq 'PUBLISHED'}">
        <c:url var="review" value="/admin/community/post/review"/>
        <form class="form-card community-review-form" method="post" action="<c:out value='${review}'/>">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="postId" value="<c:out value='${post.id}'/>">
            <label for="review-opinion">审核意见</label>
            <textarea class="sz-field" id="review-opinion" name="opinion" rows="5" maxlength="500" required></textarea>

            <%-- 根据帖子状态展示通过、驳回或下架按钮 --%>
            <div class="community-actions"><c:choose>
                <c:when test="${post.status eq 'REVIEW' or post.status eq 'REVISION_REVIEW'}">
                    <button class="sz-button sz-button-primary" name="result" value="PASS" type="submit">通过</button>
                    <button class="sz-button sz-button-danger" name="result" value="REJECT" type="submit">驳回</button>
                </c:when>
                <c:otherwise><button class="sz-button sz-button-danger" name="result" value="OFFLINE" type="submit">下架</button></c:otherwise>
            </c:choose></div>
        </form>
    </c:if>

    <%-- 已下架帖子允许管理员重新送审 --%>
    <c:if test="${post.status eq 'OFFLINE'}">
        <c:url var="resubmit" value="/admin/community/post/${post.id}/resubmit"/>
        <form method="post" action="<c:out value='${resubmit}'/>">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <button class="sz-button sz-button-primary" type="submit">送回审核队列</button>
        </form>
    </c:if>
</section>