<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="sideUri" value="${pageContext.request.requestURI}"/>
<c:set var="sideQa" value="${empty loginUser ? '/preview/qa' : '/qa/session/list'}"/>
<c:set var="sideExpert" value="${empty loginUser ? '/preview/expertQ' : '/expert/question/list'}"/>
<c:set var="sideField" value="${empty loginUser ? '/preview/field' : '/field/tasks'}"/>
<aside class="sz-web68-side" aria-labelledby="web68-side-title">
    <h2 id="web68-side-title">探索森知</h2>
    <ul>
        <li><a href="${ctx}/" <c:if test="${sideUri eq ctx.concat('/') or fn:endsWith(sideUri,'/index')}">aria-current="page"</c:if>>平台首页</a></li>
        <li><a href="${ctx}/identify/task/new?shell=public" <c:if test="${fn:contains(sideUri,'/identify/')}">aria-current="page"</c:if>>识图</a></li>
        <li><a href="${ctx}/audio/task/new?shell=public" <c:if test="${fn:contains(sideUri,'/audio/')}">aria-current="page"</c:if>>知音</a></li>
        <li><a href="${ctx}/species/list" <c:if test="${fn:contains(sideUri,'/species/')}">aria-current="page"</c:if>>物种图鉴</a></li>
        <li><a href="${ctx}${sideQa}" <c:if test="${fn:contains(sideUri,'/qa/')}">aria-current="page"</c:if>>知道</a></li>
        <li><a href="${ctx}/community/posts" <c:if test="${fn:contains(sideUri,'/community/')}">aria-current="page"</c:if>>社区交流</a></li>
        <li><a href="${ctx}${sideExpert}" <c:if test="${fn:contains(sideUri,'/expert/question/')}">aria-current="page"</c:if>>专家问答</a></li>
        <li><a href="${ctx}${sideField}" <c:if test="${fn:contains(sideUri,'/field/')}">aria-current="page"</c:if>>野外作业</a></li>
        <li><a href="${ctx}/science" <c:if test="${fn:contains(sideUri,'/science/')}">aria-current="page"</c:if>>科普内容</a></li>
        <li><a href="${ctx}/announcements" <c:if test="${fn:contains(sideUri,'/announcements/')}">aria-current="page"</c:if>>平台公告</a></li>
    </ul>
</aside>
