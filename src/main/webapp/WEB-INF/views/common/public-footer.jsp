<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<footer class="sz-public-footer">
    <div class="sz-public-footer-inner">
        <div class="sz-footer-brand">
            <div class="sz-footer-logo"><img class="sz-web68-logo" src="${ctx}/static/img/senzhi-wordmark.svg?v=20261208c" alt="森知" width="88" height="44"></div>
            <p>野生动植物识别与知识服务平台。<br>让每一次发现，都成为认识自然的开始。</p>
        </div>
        <c:choose>
            <c:when test="${empty loginUser}">
                <c:set var="fSpecies" value="/species/list"/>
                <c:set var="fIdentify" value="/identify/task/new?shell=public"/>
                <c:set var="fAudio" value="/audio/task/new?shell=public"/>
                <c:set var="fQa" value="/preview/qa"/>
                <c:set var="fExpert" value="/expert/question/hub"/>
                <c:set var="fField" value="/preview/field"/>
            </c:when>
            <c:otherwise>
                <c:set var="fSpecies" value="/species/list"/>
                <c:set var="fIdentify" value="/identify/file/list"/>
                <c:set var="fAudio" value="/audio/task/new"/>
                <c:set var="fQa" value="/qa/session/list"/>
                <c:set var="fExpert" value="/expert/question/list"/>
                <c:set var="fField" value="/field/task"/>
            </c:otherwise>
        </c:choose>
        <nav class="sz-footer-col" aria-label="探索">
            <h4>探索</h4>
            <a href="${ctx}${fSpecies}">物种图鉴</a>
            <a href="${ctx}${fIdentify}">识图</a>
            <a href="${ctx}${fAudio}">知音</a>
            <a href="${ctx}${fQa}">知道</a>
        </nav>
        <nav class="sz-footer-col" aria-label="参与">
            <h4>参与</h4>
            <a href="${ctx}/community/posts">社区交流</a>
            <a href="${ctx}${fExpert}">专家问答</a>
            <a href="${ctx}${fField}">野外作业</a>
        </nav>
        <nav class="sz-footer-col" aria-label="关于">
            <h4>关于</h4>
            <a href="${ctx}/#explore">平台简介</a>
            <a href="${ctx}/science">科普内容</a>
            <a href="${ctx}/announcements">平台公告</a>
            <a href="${ctx}/hello">系统状态</a>
        </nav>
    </div>
    <div class="sz-public-footer-bottom">
        <p>© 2026 森知 · 北京林业大学 JavaWeb 课程设计</p>
    </div>
</footer>
