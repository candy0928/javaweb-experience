<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>角色授权 · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
</head>
<body>
<header class="topbar">
    <strong>森知平台</strong>
    <span class="badge">角色授权</span>
    <span class="spacer"></span>
    <span class="user-name"><c:out value="${loginUser.realName}"/></span>
    <a href="${ctx}/logout" class="logout">退出系统</a>
</header>

<main class="container">
    <h1>角色授权</h1>

    <c:if test="${not empty errMsg}">
        <div class="alert-error"><c:out value="${errMsg}"/></div>
    </c:if>

    <table class="table">
        <tr><th style="width:160px">账号</th><td><c:out value="${target.account}"/></td></tr>
        <tr><th>姓名</th><td><c:out value="${target.realName}"/></td></tr>
        <tr><th>当前状态</th><td><c:out value="${target.statusLabel}"/></td></tr>
        <tr><th>当前角色</th>
            <td>
                <c:forEach items="${currentRoles}" var="r" varStatus="s">
                    <span class="badge"><c:out value="${r}"/></span><c:if test="${!s.last}"> </c:if>
                </c:forEach>
                <c:if test="${empty currentRoles}">（无）</c:if>
            </td>
        </tr>
    </table>

    <form method="post" action="${ctx}/admin/user/role">
        <input type="hidden" name="id" value="${target.id}">
        <h2>可分配角色</h2>
        <p class="hint">勾选 = 授予，取消勾选 = 撤销（撤销会记录原因）。超级管理员不在列表中，只能由初始化脚本创建。</p>
        <table class="table">
            <thead><tr><th style="width:60px">勾选</th><th>角色码</th><th>角色名</th></tr></thead>
            <tbody>
            <c:forEach items="${roleOptions}" var="r">
                <tr>
                    <td>
                        <input type="checkbox" name="roleCodes" value="${r.roleCode}"
                               <c:if test="${currentRoles.contains(r.roleCode)}">checked</c:if>>
                    </td>
                    <td><c:out value="${r.roleCode}"/></td>
                    <td><c:out value="${r.roleName}"/></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
        <p>
            <button type="submit" class="btn-mini">保存授权</button>
            <a href="${ctx}/admin/user/list" class="btn-mini">返回列表</a>
        </p>
    </form>
</main>
</body>
</html>
