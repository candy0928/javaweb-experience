<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<%-- 引入社区公共样式 --%>
<jsp:include page="community_styles.jsp"/>

<%-- 初始化公共列表组件，传入分页数据，禁用批量删除 --%>
<section class="sz-panel sz-list-ui" id="community-review" data-list-ui data-can-delete="false"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}">

    <%-- 生成举报管理与帖子审核列表的访问路径 --%>
    <c:url var="reports" value="/admin/community/report/list"/>
    <c:url var="listUrl" value="${listBasePath}"/>

    <%-- 管理员导航栏：帖子审核与举报管理，标记当前页面 --%>
    <nav class="community-nav community-admin-nav" aria-label="内容审核台">
        <a class="sz-button community-admin-nav-button" href="<c:out value='${listUrl}'/>" aria-current="page">帖子审核</a>
        <a class="sz-button community-admin-nav-button" href="<c:out value='${reports}'/>">举报管理</a>
    </nav>

    <%-- 显示业务操作结果提示 --%>
    <c:if test="${not empty notice}"><p role="status"><c:out value="${notice}"/></p></c:if>

    <%-- 筛选表单：通过 GET 请求提交筛选条件 --%>
    <form method="get" action="<c:out value='${listUrl}'/>" class="sz-list-filter community-admin-filter" data-list-filter role="search">

        <%-- 筛选时保留当前每页显示数量 --%>
        <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">

        <%-- 标题关键词筛选及回显 --%>
        <label class="community-admin-filter-field community-admin-filter-keyword">标题关键词
            <input class="sz-field" type="search" name="keyword" maxlength="200" value="<c:out value='${listFilters.keyword}'/>" placeholder="请输入关键词">
        </label>

        <%-- 遍历状态字典，生成状态筛选选项并回显当前状态 --%>
        <label class="community-admin-filter-field">状态
            <select class="sz-field" name="status">
                <c:forEach items="${statusOptions}" var="option">
                    <option value="<c:out value='${option.key}'/>"<c:if test="${option.key eq listFilters.status}"> selected</c:if>><c:out value="${option.value}"/></option>
                </c:forEach>
            </select>
        </label>

        <%-- 遍历分类字典，生成分类筛选选项并回显当前分类 --%>
        <label class="community-admin-filter-field">分类
            <select class="sz-field" name="category">
                <option value="">全部分类</option>
                <c:forEach items="${categories}" var="option">
                    <option value="<c:out value='${option.key}'/>"<c:if test="${option.key eq listFilters.category}"> selected</c:if>><c:out value="${option.value}"/></option>
                </c:forEach>
            </select>
        </label>

        <button class="sz-button community-admin-filter-submit" type="submit">筛选</button>
    </form>

    <%-- 查询结果为空时显示提示 --%>
    <c:if test="${empty page.list}"><p class="sz-state sz-state-empty">没有符合条件的帖子</p></c:if>

    <%-- 查询结果非空时展示帖子审核列表 --%>
    <c:if test="${not empty page.list}">
        <div class="sz-table-wrap"><table class="sz-table community-admin-table community-review-table">
            <thead><tr><th scope="col">标题</th><th scope="col">分类</th>
                <th scope="col">作者 ID</th><th scope="col">状态</th><th scope="col">操作</th></tr></thead>
            <tbody>

            <%-- 遍历当前页帖子，生成审核详情链接 --%>
            <c:forEach items="${page.list}" var="item">
                <c:url var="detail" value="/admin/community/post/${item.id}"/>
                <tr><td><c:out value="${item.title}"/></td><td><c:out value="${item.categoryLabel}"/></td>
                    <td><c:out value="${item.authorId}"/></td><td><c:out value="${item.statusLabel}"/></td>
                    <td><a class="sz-button community-admin-action" href="<c:out value='${detail}'/>">查看详情</a></td></tr>
            </c:forEach>
            </tbody>
        </table></div>
    </c:if>

    <%-- 引入公共分页组件，仅使用分页部分 --%>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>