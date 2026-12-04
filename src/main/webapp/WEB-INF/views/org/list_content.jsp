<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/admin/org/list" scope="request"/>
<section class="sz-panel sz-list-ui" id="org-list" data-ctx="${ctx}" data-status-url="${ctx}/api/org/status">
    <header class="sz-panel-heading"><h2>调查单位</h2>
        <c:if test="${canManage}">
            <a class="sz-button sz-button-primary" href="${ctx}/admin/org/new">新建单位</a>
        </c:if>
    </header>

    <c:if test="${!canManage}">
        <p class="sz-list-hint">当前账号没有单位管理权限（ORG_MEMBER），只能查看。</p>
    </c:if>

    <div class="sz-table-scroll" role="region" aria-label="单位列表，可横向滚动" tabindex="0">
        <table class="sz-table sz-wide-table">
            <thead>
            <tr>
                <th>ID</th>
                <th>单位编号</th>
                <th>单位名称</th>
                <th>联系方式</th>
                <th>在岗成员</th>
                <th>作业区</th>
                <th>状态</th>
                <th>创建时间</th>
                <th class="sz-actions-column">操作</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach items="${page.list}" var="o">
                <tr>
                    <td><c:out value="${o.id}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${empty o.orgCode}">-</c:when>
                            <c:otherwise><code><c:out value="${o.orgCode}"/></code></c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <c:out value="${o.orgName}"/>
                        <c:if test="${not empty o.intro}">
                            <div class="sz-count"><c:out value="${o.intro}"/></div>
                        </c:if>
                    </td>
                    <td>
                        <c:choose>
                            <c:when test="${empty o.contact}">-</c:when>
                            <c:otherwise><c:out value="${o.contact}"/></c:otherwise>
                        </c:choose>
                    </td>
                    <td><c:out value="${o.memberCount}"/> 人</td>
                    <td><c:out value="${o.areaCount}"/> 个</td>
                    <td><c:out value="${o.statusLabel}"/></td>
                    <td><fmt:formatDate value="${o.createTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></td>
                    <td class="sz-actions-column">
                        <c:choose>
                            <c:when test="${canManage}">
                                <a class="sz-button" href="${ctx}/admin/org/member/list?orgId=${o.id}">成员</a>
                                <a class="sz-button" href="${ctx}/admin/org/edit?id=${o.id}">编辑</a>
                                <button type="button" class="sz-button" data-org-status="${o.id}"
                                        data-org-target="${o.status == 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'}"
                                        title="${o.status == 'ACTIVE' ? '停用前要求本单位没有启用中的作业区' : '重新启用该单位'}">
                                        ${o.status == 'ACTIVE' ? '停用' : '启用'}
                                </button>
                            </c:when>
                            <c:otherwise><span class="sz-count">只读</span></c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty page.list}">
                <tr><td colspan="9" class="sz-state sz-state-empty">暂无单位，点「新建单位」添加一个</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>

    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
    <div class="sz-state sz-state-loading" role="status" hidden>正在加载列表…</div>
    <div class="sz-state sz-state-error" role="alert" hidden>列表加载失败，请刷新重试。</div>
</section>
