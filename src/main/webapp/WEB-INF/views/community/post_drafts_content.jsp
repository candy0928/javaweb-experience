<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="draftBox" value="${listBasePath eq '/community/post/drafts'}"/>
<c:url var="batchUrl" value="/community/post/batchDelete"/>
<jsp:include page="community_styles.jsp"/>
<section class="sz-panel" <c:if test="${draftBox}">data-list-ui
         data-can-delete="${canPost}" data-delete-url="<c:out value='${batchUrl}'/>"
         data-object-label="草稿" data-delete-impact="仅逻辑删除本人草稿，保留业务历史。"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}"</c:if>>
    <jsp:include page="community_navigation.jsp"/>
    <c:if test="${not empty notice}"><p role="status"><c:out value="${notice}"/></p></c:if>
    <c:if test="${draftBox}">
        <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>
        <script>
            (function () {
                var root = document.currentScript.closest('section');
                if (!root) return;
                // 仅隐藏草稿箱中的两句常驻提示，保留公共组件及动态反馈。
                root.querySelectorAll('p.sz-list-hint.sz-list-feedback').forEach(function (node) {
                    if (node.textContent.trim() === '仅选择当前页，翻页或更改筛选会清空选择。') {
                        node.style.display = 'none';
                    }
                });
                var hint = root.querySelector('[data-list-delete-reason]');
                if (!hint) return;
                function updateHint() {
                    hint.style.display = hint.textContent.trim() === '请先选择需要删除的记录。' ? 'none' : '';
                }
                updateHint();
                new MutationObserver(updateHint).observe(hint, {
                    childList: true, characterData: true, subtree: true
                });
            })();
        </script>
    </c:if>
        <c:url var="filterUrl" value="${listBasePath}"/>
        <form class="community-search community-owned-search" method="get" action="<c:out value='${filterUrl}'/>" data-list-filter role="search">
            <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">
            <label class="community-search-field">
                <span class="sr-only">关键词</span>
                <input class="sz-field" type="search" name="keyword" maxlength="200" value="<c:out value='${listFilters.keyword}'/>" placeholder="请输入关键词">
            </label>
            <c:if test="${not draftBox}">
            <label class="community-status-field">
                <span class="sr-only">状态</span>
                <select class="sz-field" name="status">
                    <option value="">全部状态</option>
                    <c:forEach items="${statusOptions}" var="option">
                        <option value="<c:out value='${option.key}'/>"<c:if test="${option.key eq listFilters.status}"> selected</c:if>><c:out value="${option.value}"/></option>
                    </c:forEach>
                </select>
            </label>
            </c:if>
            <button class="sz-button community-owned-search-submit" type="submit">筛选</button>
        </form>
    <c:if test="${empty page.list}"><p class="sz-state sz-state-empty">没有符合条件的帖子</p></c:if>
    <c:if test="${not empty page.list}">
        <div class="sz-table-wrap">
            <table class="sz-table community-owned-post-table">
                <thead>
                <tr>
                    <c:if test="${draftBox}"><th class="community-col-select" scope="col">选择</th></c:if>
                    <th class="community-col-title" scope="col">标题</th>
                    <th class="community-col-category" scope="col">分类</th>
                    <th class="community-col-status" scope="col">状态</th>
                    <th class="community-col-actions" scope="col">操作</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach items="${page.list}" var="item">
                    <tr>
                        <c:if test="${draftBox}">
                            <td class="community-col-select">
                                <input type="checkbox" data-list-row value="<c:out value='${item.id}'/>"
                                       aria-label="选择草稿 <c:out value='${item.id}'/>">
                            </td>
                        </c:if>
                        <td class="community-col-title">
                            <div class="community-post-title-cell">
                                <c:if test="${not empty postThumbs[item.id]}">
                                    <c:url var="thumbUrl" value="/community/post/${item.id}/image/${postThumbs[item.id]}"/>
                                    <img class="sz-post-thumb" src="<c:out value='${thumbUrl}'/>" alt="帖子图片">
                                </c:if>
                                <span><c:out value="${item.title}"/></span>
                            </div>
                        </td>
                        <td class="community-col-category"><c:out value="${item.categoryLabel}"/></td>
                        <td class="community-col-status">
                            <c:out value="${item.statusLabel}"/>
                            <c:if test="${item.status eq 'REVISION_REVIEW'}">
                                <p>修订审核中，公开页面仍显示原版本</p>
                            </c:if>
                            <c:if test="${(item.status eq 'REJECTED' or item.status eq 'OFFLINE') and not empty item.reviewOpinion}">
                                <p>${item.status eq 'OFFLINE' ? '下架原因' : '退回原因'}：<c:out value="${item.reviewOpinion}"/></p>
                            </c:if>
                        </td>
                        <td class="community-col-actions">
                            <div class="community-row-actions">
                                <c:if test="${canPost and (item.status eq 'DRAFT' or item.status eq 'REJECTED' or item.status eq 'PUBLISHED' or item.status eq 'REVISION_REVIEW')}">
                                    <c:url var="edit" value="/community/post/${item.id}/edit"/>
                                    <a class="sz-button community-row-action" href="<c:out value='${edit}'/>"><c:out value="${item.status eq 'REJECTED' ? '编辑补正' : (item.status eq 'PUBLISHED' ? '修改' : '编辑')}"/></a>
                                </c:if>
                                <c:if test="${canPost and item.status eq 'DRAFT'}">
                                    <c:url var="remove" value="/community/post/${item.id}/delete"/>
                                    <form method="post" action="<c:out value='${remove}'/>">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                        <button type="submit" class="sz-button community-row-action">删除草稿</button>
                                    </form>
                                </c:if>
                                <c:if test="${canPost and (item.status eq 'DRAFT' or item.status eq 'OFFLINE' or item.status eq 'REJECTED')}">
                                    <c:url var="submit" value="/community/post/${item.id}/submit"/>
                                    <form method="post" action="<c:out value='${submit}'/>">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">
                                        <button type="submit" class="sz-button community-row-action">提交审核</button>
                                    </form>
                                </c:if>
                                <c:if test="${item.status eq 'PUBLISHED' or item.status eq 'REVISION_REVIEW'}">
                                    <c:url var="detail" value="/community/posts/${item.id}"/>
                                    <a class="sz-button community-row-action" href="<c:out value='${detail}'/>">查看公开帖子</a>
                                </c:if>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:if>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>
