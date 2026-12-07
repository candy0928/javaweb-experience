<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-panel">
    <p><a class="sz-text-link" href="${ctx}/admin/role/func/list">← 返回身份列表</a></p>
    <h2>身份：<c:out value="${role.roleName}"/> <span class="sz-badge"><c:out value="${role.roleCode}"/></span></h2>
    <p class="m2-muted">勾选 = 授予该身份此权限；取消勾选 = 收回。保存后立即影响拥有该身份的账号。</p>
    <form method="post" action="${ctx}/admin/role/${role.id}/func">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <div class="sz-table-scroll">
            <table class="sz-table">
                <thead><tr><th>勾选</th><th>权限码</th><th>权限名称</th><th>所属模块</th></tr></thead>
                <tbody>
                <c:forEach items="${funcs}" var="f">
                    <tr>
                        <td><input type="checkbox" name="funcIds" value="${f.id}" <c:if test="${f.granted}">checked</c:if>></td>
                        <td><code><c:out value="${f.funcCode}"/></code></td>
                        <td><c:out value="${f.funcName}"/></td>
                        <td><c:out value="${f.module}"/></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
        <p><button class="sz-button sz-button-primary" type="submit">保存权限</button></p>
    </form>
</section>
