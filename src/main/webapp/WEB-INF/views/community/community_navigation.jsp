<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:url var="published" value="/community/posts"/>
<c:url var="mine" value="/community/post/mine"/>
<c:url var="drafts" value="/community/post/drafts"/>
<c:url var="newPost" value="/community/post/new"/>
<nav class="community-nav" aria-label="社区业务导航">
    <a class="sz-button" href="<c:out value='${published}'/>"<c:if test="${communityNav eq 'public'}"> aria-current="page"</c:if>>社区帖子</a>
    <c:if test="${canViewOwned}">
        <a class="sz-button" href="<c:out value='${mine}'/>"<c:if test="${communityNav eq 'mine'}"> aria-current="page"</c:if>>我的帖子</a>
    </c:if>
    <c:if test="${canPost}">
        <a class="sz-button" href="<c:out value='${drafts}'/>"<c:if test="${communityNav eq 'drafts'}"> aria-current="page"</c:if>>草稿箱</a>
        <a class="sz-button sz-button-primary" href="<c:out value='${newPost}'/>"<c:if test="${communityNav eq 'new'}"> aria-current="page"</c:if>>新建帖子</a>
    </c:if>
    <c:if test="${communityNav eq 'edit'}">
        <span class="sz-badge sz-badge-success" aria-current="page"><c:out value="${editorTitle}"/></span>
    </c:if>
</nav>
