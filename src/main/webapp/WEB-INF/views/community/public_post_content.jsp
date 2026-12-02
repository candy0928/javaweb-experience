<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<article class="sz-panel">
    <c:url var="back" value="/community/posts"/>
    <a href="<c:out value='${back}'/>">返回社区帖子</a>
    <c:if test="${not empty notice}"><p role="status"><c:out value="${notice}"/></p></c:if>
    <h1><c:out value="${post.title}"/></h1>
    <p><c:out value="${post.categoryLabel}"/> · <c:out value="${post.authorName}" default="社区用户"/>
        · <fmt:formatDate value="${post.publishTime}" pattern="yyyy-MM-dd HH:mm"/></p>
    <div style="white-space: pre-wrap; overflow-wrap: anywhere;"><c:out value="${post.content}"/></div>
    <c:if test="${canReport}">
        <c:url var="report" value="/community/posts/${post.id}/report"/>
        <form method="post" action="<c:out value='${report}'/>">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <p><label for="report-reason">举报原因</label></p>
            <textarea id="report-reason" name="reason" rows="4" maxlength="500" required></textarea>
            <p><button class="sz-button" type="submit">提交举报</button></p>
        </form>
    </c:if>
</article>
