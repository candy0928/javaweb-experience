<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-list-page">
    <header class="sz-page-heading">
        <div>
            <p class="sz-eyebrow">建设中的入口</p>
            <h1><c:out value="${todoTitle}"/></h1>
        </div>
    </header>
    <p class="sz-hint"><c:out value="${todoNote}"/></p>
    <p style="margin-top:24px">
        <a class="sz-button sz-button-primary" href="${ctx}/home">返回工作台</a>
    </p>
</section>
