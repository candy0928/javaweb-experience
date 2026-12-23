<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<jsp:include page="community_styles.jsp"/>
<section class="sz-panel community-moderation">

    <%-- 返回举报列表及展示操作提示 --%>
    <c:url var="list" value="/admin/community/post/list"><c:param name="tab" value="reports"/></c:url>
    <a class="sz-button" href="<c:out value='${list}'/>">返回举报列表</a>
    <c:if test="${not empty notice}"><p role="status"><c:out value="${notice}"/></p></c:if>

    <%-- 展示举报基本信息 --%>
    <header class="community-moderation-header">
        <h1>举报 #<c:out value="${report.id}"/></h1>
        <p class="community-meta"><span class="sz-badge sz-badge-success"><c:out value="${report.statusLabel}"/></span>
            <span>举报人 ID <c:out value="${report.reporterId}"/></span></p>
    </header>

    <%-- 展示被举报帖子的原始当前版本，不跳转到独立帖子审核页 --%>
    <section class="community-review-section community-report-target">
    <h2>目标帖子 #<c:out value="${report.bizId}"/></h2>
    <c:choose>
        <c:when test="${not empty targetPost}">
            <header class="community-report-target-header">
                <h3><c:out value="${targetPost.title}"/></h3>
                <p class="community-meta">
                    <span class="sz-badge"><c:out value="${targetPost.categoryLabel}"/></span>
                    <span class="sz-badge sz-badge-success"><c:out value="${targetPost.statusLabel}"/></span>
                    <span>作者 ID <c:out value="${targetPost.authorId}"/></span>
                </p>
            </header>
            <c:if test="${not empty targetPostImages}">
                <div class="sz-post-image-grid sz-post-image-gallery">
                    <c:forEach items="${targetPostImages}" var="fid">
                        <figure class="sz-post-image-item">
                            <img src="${pageContext.request.contextPath}/community/post/${targetPost.id}/image/${fid}" alt="帖子图片" loading="lazy">
                        </figure>
                    </c:forEach>
                </div>
            </c:if>
            <div class="community-prose community-report-target-body"><c:out value="${targetPost.content}"/></div>
        </c:when>
        <c:otherwise>
            <p>帖子已不可用</p>
        </c:otherwise>
    </c:choose>
    </section>

    <%-- 展示用户填写的举报原因 --%>
    <section class="community-review-section"><h2>举报原因</h2>
        <div class="community-prose"><c:out value="${report.reason}"/></div>
    </section>

    <c:choose>
        <%-- 待处理举报：展示举报处理表单 --%>
        <c:when test="${report.status eq 'PENDING'}">
            <c:url var="handle" value="/admin/community/report/handle"/>
            <form class="form-card community-review-form" method="post" action="<c:out value='${handle}'/>">
                <input type="hidden" name="reportId" value="<c:out value='${report.id}'/>">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <label for="handle-opinion">处理意见</label>
                <textarea class="sz-field" id="handle-opinion" name="opinion" rows="5" maxlength="500" required></textarea>

                <%-- 仅已发布帖子显示举报成立并下架按钮 --%>
                <div class="community-actions">
                    <c:choose>
                        <c:when test="${report.postStatus eq 'PUBLISHED'}"><button class="sz-button sz-button-danger" name="status" value="ACCEPTED" type="submit">举报成立并下架</button></c:when>
                        <c:otherwise><span>当前帖子无法再次下架，请核对相关处理记录。</span></c:otherwise>
                    </c:choose>
                    <button class="sz-button" name="status" value="REJECTED" type="submit">举报不成立</button>
                </div>
            </form>
        </c:when>

        <%-- 已处理举报：展示处理人、处理时间及处理意见 --%>
        <c:otherwise>
            <section class="community-review-section">
                <h2>处理记录</h2>
                <p class="community-meta"><span>处理人 ID <c:out value="${report.handlerId}"/></span>
                    <span><fmt:formatDate value="${report.handleTime}" pattern="yyyy-MM-dd HH:mm"/></span></p>
                <h3>处理意见</h3><div class="community-prose"><c:out value="${report.handleOpinion}"/></div>
            </section>
        </c:otherwise>
    </c:choose>
</section>
