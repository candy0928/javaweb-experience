<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<section class="sz-panel">
    <c:url var="mine" value="/community/post/mine"/><c:url var="drafts" value="/community/post/drafts"/>
    <c:url var="newPost" value="/community/post/new"/><c:url var="published" value="/community/posts"/>
    <p><a href="<c:out value='${mine}'/>">我的帖子</a> · <a href="<c:out value='${published}'/>">社区帖子</a>
        <c:if test="${canPost}"> · <a href="<c:out value='${drafts}'/>">草稿箱</a> · <a href="<c:out value='${newPost}'/>">新建帖子</a></c:if>
    </p>
    <c:if test="${not empty notice}"><p role="status"><c:out value="${notice}"/></p></c:if>
    <c:if test="${listBasePath ne '/community/post/drafts'}">
        <c:url var="filterUrl" value="${listBasePath}"/>
        <form method="get" action="<c:out value='${filterUrl}'/>">
            <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">
            <label>状态
                <select name="status">
                    <option value="">全部状态</option>
                    <c:forEach items="${statusOptions}" var="option">
                        <option value="<c:out value='${option.key}'/>"<c:if test="${option.key eq listFilters.status}"> selected</c:if>><c:out value="${option.value}"/></option>
                    </c:forEach>
                </select>
            </label>
            <button class="sz-button" type="submit">筛选</button>
        </form>
    </c:if>
    <c:if test="${empty page.list}"><p class="sz-state sz-state-empty">没有符合条件的帖子</p></c:if>
    <c:if test="${not empty page.list}">
        <div class="sz-table-wrap"><table class="sz-table">
            <thead><tr><th scope="col">标题</th><th scope="col">分类</th><th scope="col">状态</th><th scope="col">操作</th></tr></thead>
            <tbody>
            <c:forEach items="${page.list}" var="item">
                <tr>
                    <td><c:out value="${item.title}"/></td><td><c:out value="${item.categoryLabel}"/></td>
                    <td><c:out value="${item.statusLabel}"/></td>
                    <td>
                        <c:if test="${canPost and item.status eq 'DRAFT'}">
                            <c:url var="edit" value="/community/post/${item.id}/edit"/>
                            <c:url var="remove" value="/community/post/${item.id}/delete"/>
                            <a href="<c:out value='${edit}'/>">编辑</a>
                            <form method="post" action="<c:out value='${remove}'/>">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                <button type="submit" class="sz-button">删除草稿</button>
                            </form>
                        </c:if>
                        <c:if test="${canPost and (item.status eq 'DRAFT' or item.status eq 'OFFLINE' or item.status eq 'REJECTED')}">
                            <c:url var="submit" value="/community/post/${item.id}/submit"/>
                            <form method="post" action="<c:out value='${submit}'/>">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">
                                <button type="submit" class="sz-button">提交审核</button>
                            </form>
                        </c:if>
                        <c:if test="${item.status eq 'PUBLISHED'}">
                            <c:url var="detail" value="/community/posts/${item.id}"/>
                            <a href="<c:out value='${detail}'/>">查看公开帖子</a>
                        </c:if>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table></div>
    </c:if>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>
