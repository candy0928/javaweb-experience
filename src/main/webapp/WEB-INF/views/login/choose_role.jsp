<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>选择登录身份 · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/base.css?v=20261221g">
    <style>
        html, body { height: 100%; }
        body.sz-role-page { margin: 0; min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 24px; background: #f2f7f5; box-sizing: border-box; }
        .sz-role-box { width: min(560px, 100%); background: #fff; border: 1px solid var(--color-border); border-radius: 20px; padding: 30px 32px; box-shadow: 0 18px 46px rgba(20, 60, 48, .12); }
        .sz-role-box > img { display: block; width: 96px; height: 48px; margin-bottom: 6px; }
        .sz-role-box h1 { margin: 10px 0 8px; font-size: 26px; color: #102d27; }
        .sz-role-box > p { margin: 0 0 14px; color: var(--color-muted); line-height: 1.8; font-size: 14px; }
        .sz-role-hint { padding: 10px 12px; border-radius: 10px; background: #f4faf7; color: #4f6b62 !important; font-size: 13px !important; }
        .sz-role-option { margin: 10px 0; }
        .sz-role-option button { width: 100%; display: flex; align-items: center; gap: 12px; padding: 14px 16px; border: 1px solid var(--color-border); border-radius: 12px; background: #fff; color: var(--color-text); cursor: pointer; font: inherit; text-align: left; }
        .sz-role-option button:hover, .sz-role-option button:focus-visible { border-color: var(--color-primary); background: #f6fbf9; outline: none; }
        .sz-role-option strong { font-size: 17px; }
        .sz-role-option .sz-role-desc { color: var(--color-muted); font-size: 12px; display: flex; flex-direction: column; gap: 2px; }
        .sz-role-option .sz-role-arrow { margin-left: auto; color: var(--color-primary); font-size: 20px; flex: none; }
        .sz-role-back { display: inline-block; margin-top: 8px; color: var(--color-primary); text-decoration: none; font-size: 14px; }
        .sz-role-back:hover { text-decoration: underline; }
    </style>
</head>
<body class="sz-role-page">
<div class="sz-role-box">
    <img src="${ctx}/static/img/senzhi-wordmark.svg?v=20261208c" alt="森知">
    <h1>选择登录身份</h1>
    <p>账号 <strong><c:out value="${pendingAccount}"/></strong> 同时拥有多个身份，请选择本次进入的身份。</p>
    <p class="sz-role-hint">不同身份看到的菜单与可访问的功能不同；进入后如需切换身份，请退出重新登录。</p>
    <c:forEach items="${roles}" var="role">
        <form class="sz-role-option" method="post" action="${ctx}/login/choose-role">
            <input type="hidden" name="roleCode" value="<c:out value='${role.roleCode}'/>">
            <button type="submit">
                <span class="sz-role-desc">
                    <strong><c:out value="${role.roleName}"/></strong>
                    <c:choose>
                        <c:when test="${role.roleCode eq 'SUPER_ADMIN'}">系统概览、账号与权限、全部管理功能</c:when>
                        <c:when test="${role.roleCode eq 'ADMIN'}">内容审核、基础资料维护、账号治理</c:when>
                        <c:when test="${role.roleCode eq 'EXPERT'}">专家问答、鉴定与答复</c:when>
                        <c:when test="${role.roleCode eq 'ORG_MANAGER'}">单位、调查项目与作业区</c:when>
                        <c:when test="${role.roleCode eq 'FIELD_WORKER'}">野外任务、现场采集与验收</c:when>
                        <c:when test="${role.roleCode eq 'USER'}">识图、知音、图鉴收藏、提问与社区</c:when>
                        <c:otherwise><c:out value="${role.roleCode}"/></c:otherwise>
                    </c:choose>
                </span>
                <span class="sz-role-arrow" aria-hidden="true">→</span>
            </button>
        </form>
    </c:forEach>
    <a class="sz-role-back" href="${ctx}/">← 返回首页</a>
</div>
</body>
</html>
