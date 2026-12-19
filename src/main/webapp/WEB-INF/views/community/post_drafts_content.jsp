
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<%-- 根据请求路径判断当前页面是否为草稿箱 --%>
<c:set var="draftBox" value="${listBasePath eq '/community/post/drafts'}"/>

<%-- 生成批量删除草稿的请求地址 --%>
<c:url var="batchUrl" value="/community/post/batchDelete"/>

<jsp:include page="community_styles.jsp"/>

<%-- 草稿箱额外配置批量删除组件所需的权限、请求地址及分页信息 --%>
<section class="sz-panel" <c:if test="${draftBox}">data-list-ui
         data-can-delete="${canPost}" data-delete-url="<c:out value='${batchUrl}'/>"
         data-object-label="草稿" data-delete-impact="仅逻辑删除本人草稿，保留业务历史。"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}"</c:if>>

    <%-- 引入社区公共导航栏 --%>
    <jsp:include page="community_navigation.jsp"/>

    <%-- 显示业务操作结果提示 --%>
    <c:if test="${not empty notice}"><p role="status"><c:out value="${notice}"/></p></c:if>

    <%-- 仅草稿箱引入公共批量选择工具栏 --%>
    <c:if test="${draftBox}">
        <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>
        <script>
            (function () {
                // 获取当前列表所在的 section 元素
                var root = document.currentScript.closest('section');
                if (!root) return;

                // 仅隐藏草稿箱中的两句常驻提示，保留公共组件及动态反馈。
                root.querySelectorAll('p.sz-list-hint.sz-list-feedback').forEach(function (node) {
                    if (node.textContent.trim() === '仅选择当前页，翻页或更改筛选会清空选择。') {
                        node.style.display = 'none';
                    }
                });

                // 获取删除操作的提示信息元素
                var hint = root.querySelector('[data-list-delete-reason]');
                if (!hint) return;

                // 隐藏默认提示，保留其他动态提示
                function updateHint() {
                    hint.style.display = hint.textContent.trim() === '请先选择需要删除的记录。' ? 'none' : '';
                }
                updateHint();

                // 监听提示内容变化，及时更新显示状态
                new MutationObserver(updateHint).observe(hint, {
                    childList: true, characterData: true, subtree: true
                });
            })();
        </script>
    </c:if>

        <%-- 一、筛选区域：根据当前页面路径生成查询地址 --%>
        <c:url var="filterUrl" value="${listBasePath}"/>

        <form class="community-search community-owned-search" method="get" action="<c:out value='${filterUrl}'/>" data-list-filter role="search">

            <%-- 筛选时保留当前每页显示条数 --%>
            <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">

            <%-- 关键词输入框，回显上一次的筛选条件 --%>
            <label class="community-search-field">
                <span class="sr-only">关键词</span>
                <input class="sz-field" type="search" name="keyword" maxlength="200" value="<c:out value='${listFilters.keyword}'/>" placeholder="请输入关键词">
            </label>

            <%-- 仅“我的帖子”提供状态筛选，草稿箱不需要 --%>
            <c:if test="${not draftBox}">
            <label class="community-status-field">
                <span class="sr-only">状态</span>
                <select class="sz-field" name="status">
                    <option value="">全部状态</option>

                    <%-- 遍历状态选项，并回显当前选中的状态 --%>
                    <c:forEach items="${statusOptions}" var="option">
                        <option value="<c:out value='${option.key}'/>"<c:if test="${option.key eq listFilters.status}"> selected</c:if>><c:out value="${option.value}"/></option>
                    </c:forEach>
                </select>
            </label>
            </c:if>
            <button class="sz-button community-owned-search-submit" type="submit">筛选</button>
        </form>

    <%-- 二、列表区域：查询结果为空时显示提示 --%>
    <c:if test="${empty page.list}"><p class="sz-state sz-state-empty">没有符合条件的帖子</p></c:if>

    <%-- 查询结果非空时渲染帖子表格 --%>
    <c:if test="${not empty page.list}">
        <div class="sz-table-wrap">
            <table class="sz-table community-owned-post-table">

                <%-- 表头：草稿箱额外显示选择列 --%>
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
                <%-- 遍历当前页的帖子，每条帖子对应表格中的一行 --%>
                <c:forEach items="${page.list}" var="item">
                    <tr>
                        <%-- 草稿箱提供复选框，用于批量删除 --%>
                        <c:if test="${draftBox}">
                            <td class="community-col-select">
                                <input type="checkbox" data-list-row value="<c:out value='${item.id}'/>"
                                       aria-label="选择草稿 <c:out value='${item.id}'/>">
                            </td>
                        </c:if>

                        <%-- 显示帖子标题及缩略图（存在时） --%>
                        <td class="community-col-title">
                            <div class="community-post-title-cell">
                                <c:if test="${not empty postThumbs[item.id]}">
                                    <c:url var="thumbUrl" value="/community/post/${item.id}/image/${postThumbs[item.id]}"/>
                                    <img class="sz-post-thumb" src="<c:out value='${thumbUrl}'/>" alt="帖子图片">
                                </c:if>
                                <span><c:out value="${item.title}"/></span>
                            </div>
                        </td>

                        <%-- 显示帖子分类的中文名称 --%>
                        <td class="community-col-category"><c:out value="${item.categoryLabel}"/></td>

                        <%-- 显示帖子状态及相关审核信息 --%>
                        <td class="community-col-status">
                            <c:out value="${item.statusLabel}"/>

                                <%-- 已发布帖子的修订版本正在审核 --%>
                            <c:if test="${item.status eq 'REVISION_REVIEW'}">
                                <p>修订审核中，公开页面仍显示原版本</p>
                            </c:if>

                            <%-- 被退回或下架的帖子显示相应审核原因 --%>
                            <c:if test="${(item.status eq 'REJECTED' or item.status eq 'OFFLINE') and not empty item.reviewOpinion}">
                                <p>${item.status eq 'OFFLINE' ? '下架原因' : '退回原因'}：<c:out value="${item.reviewOpinion}"/></p>
                            </c:if>
                        </td>

                        <%-- 三、操作区域：根据用户权限和帖子状态显示不同按钮 --%>
                        <td class="community-col-actions">
                            <div class="community-row-actions">

                                <%-- 编辑功能：允许编辑草稿、退回、已发布及修订审核中的帖子 --%>
                                <c:if test="${canPost and (item.status eq 'DRAFT' or item.status eq 'REJECTED' or item.status eq 'PUBLISHED' or item.status eq 'REVISION_REVIEW')}">
                                    <c:url var="edit" value="/community/post/${item.id}/edit"/>

                                    <%-- 根据帖子状态决定编辑按钮的显示文字 --%>
                                    <a class="sz-button community-row-action" href="<c:out value='${edit}'/>"><c:out value="${item.status eq 'REJECTED' ? '编辑补正' : (item.status eq 'PUBLISHED' ? '修改' : '编辑')}"/></a>
                                </c:if>

                                <%-- 删除功能：仅允许有发帖权限的用户删除草稿 --%>
                                <c:if test="${canPost and item.status eq 'DRAFT'}">
                                    <c:url var="remove" value="/community/post/${item.id}/delete"/>
                                    <form method="post" action="<c:out value='${remove}'/>">

                                        <%-- 携带 CSRF Token，防止跨站请求伪造 --%>
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                        <button type="submit" class="sz-button community-row-action">删除草稿</button>
                                    </form>
                                </c:if>

                                <%-- 提交审核：草稿、已下架及被退回的帖子可以提交审核 --%>
                                <c:if test="${canPost and (item.status eq 'DRAFT' or item.status eq 'OFFLINE' or item.status eq 'REJECTED')}">
                                    <c:url var="submit" value="/community/post/${item.id}/submit"/>
                                    <form method="post" action="<c:out value='${submit}'/>">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">

                                        <%-- 提交审核时传递当前每页显示条数 --%>
                                        <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">
                                        <button type="submit" class="sz-button community-row-action">提交审核</button>
                                    </form>
                                </c:if>

                                <%-- 已发布及修订待审帖子均查看当前公开版本 --%>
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

    <%-- 四、分页区域：引入公共分页组件 --%>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>
