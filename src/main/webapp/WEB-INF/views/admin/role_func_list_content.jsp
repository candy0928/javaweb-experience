<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261211a">
<section class="sz-list-page">
    <c:if test="${param.ok == '1'}"><p class="sz-alert sz-alert-success" role="status">权限已保存。</p></c:if>

    <div class="sz-table-scroll" role="region" aria-label="身份与权限列表" tabindex="0">
        <table class="sz-table sz-wide-table sz-role-table">
            <thead><tr><th>ID</th><th>身份名称</th><th>关联账号数</th><th>权限数</th><th>操作</th></tr></thead>
            <tbody>
            <c:forEach items="${roles}" var="r">
                <tr>
                    <td><c:out value="${r.id}"/></td>
                    <td><c:out value="${r.roleName}"/></td>
                    <td><c:out value="${r.userCount}"/></td>
                    <td><c:out value="${r.funcCount}"/></td>
                    <td>
                        <a class="sz-button" href="${ctx}/admin/role/${r.id}/func">配置权限</a>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</section>
