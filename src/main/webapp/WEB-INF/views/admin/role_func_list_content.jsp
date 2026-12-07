<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-panel">
    <c:if test="${param.ok == '1'}"><p class="sz-alert sz-alert-success" role="status">权限已保存。</p></c:if>
    <h2>身份与权限</h2>
    <p class="m2-muted">
        人员（sys_user）通过「人员-身份」关联获得身份（sys_role），身份再通过「身份-权限」关联获得权限（sys_func）。
        一个账号可以有多个身份，权限取并集。
    </p>
    <div class="sz-table-scroll">
        <table class="sz-table">
            <thead><tr><th>ID</th><th>身份码</th><th>身份名称</th><th>关联账号数</th><th>权限数</th><th>操作</th></tr></thead>
            <tbody>
            <c:forEach items="${roles}" var="r">
                <tr>
                    <td><c:out value="${r.id}"/></td>
                    <td><code><c:out value="${r.roleCode}"/></code></td>
                    <td><c:out value="${r.roleName}"/></td>
                    <td><c:out value="${r.userCount}"/></td>
                    <td><c:out value="${r.funcCount}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${r.isSuper == 1}"><span class="sz-count">全部权限（不可配置）</span></c:when>
                            <c:otherwise><a class="sz-button" href="${ctx}/admin/role/${r.id}/func">配置权限</a></c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</section>
