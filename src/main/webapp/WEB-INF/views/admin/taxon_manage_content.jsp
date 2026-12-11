<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261211a">
<section class="sz-list-page sz-list-ui" data-list-ui data-can-delete="true"
           data-delete-url="${ctx}/admin/taxon/batchDelete" data-object-label="分类"
           data-delete-impact="有子分类或关联物种的分类会被拒绝删除。"
           data-total="${rows.size()}" data-page-num="1" data-page-size="50">
      <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>
    <c:if test="${not empty okMsg}"><p class="sz-alert sz-alert-success" role="status"><c:out value="${okMsg}"/></p></c:if>
    <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger" role="alert"><c:out value="${errMsg}"/></p></c:if>

    <c:choose>
        <c:when test="${not empty renameNode}">
            <form class="sz-list-filter sz-config-filter" method="post" action="${ctx}/admin/taxon/${renameNode.id}/rename">
                <input type="hidden" name="pageSize" value="1">
                <label>重命名分类
                    <input type="text" name="nameCn" required maxlength="100" value="<c:out value='${renameNode.nameCn}'/>">
                </label>
                <label>拉丁名
                    <input type="text" name="nameLatin" maxlength="150" value="<c:out value='${renameNode.nameLatin}'/>">
                </label>
                <button type="submit" class="sz-button sz-button-primary">保存</button>
                <a class="sz-button" href="${ctx}/admin/taxon/manage">取消</a>
            </form>
        </c:when>
        <c:otherwise>
            <form class="sz-list-filter sz-config-filter" method="post" action="${ctx}/admin/taxon/add">
                <label>上级分类
                    <select name="parentId">
                        <option value="">（根分类）</option>
                        <c:forEach items="${treeOptions}" var="n">
                            <option value="${n.id}" <c:if test="${addParent eq n.id}">selected</c:if>><c:out value="${n.nameCn}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <label>阶元
                    <select name="rankLevel">
                        <c:forEach items="${rankOptions}" var="rank"><option value="${rank[0]}"><c:out value="${rank[1]}"/></option></c:forEach>
                    </select>
                </label>
                <label>中文名
                    <input type="text" name="nameCn" required maxlength="100" placeholder="如：蔷薇科">
                </label>
                <label>拉丁名
                    <input type="text" name="nameLatin" maxlength="150" placeholder="选填">
                </label>
                <button type="submit" class="sz-button sz-button-primary">新增分类</button>
            </form>
        </c:otherwise>
    </c:choose>

    <div class="sz-table-scroll" role="region" aria-label="分类目录树" tabindex="0">
        <table class="sz-table sz-wide-table sz-taxon-table">
            <thead><tr><th class="sz-check-column">选择</th><th>分类名称</th><th>拉丁名</th><th>阶元</th><th>操作</th></tr></thead>
            <tbody>
            <c:forEach items="${rows}" var="row">
                <tr>
                    <td><input type="checkbox" data-list-row value="${row.node.id}" aria-label="选择分类 ${row.node.id}"></td>
                    <td>
                        <span style="display:inline-block;padding-left:${row.depth * 18}px">
                            <c:if test="${row.depth > 0}">└ </c:if><c:out value="${row.node.nameCn}"/>
                        </span>
                    </td>
                    <td><c:out value="${row.node.nameLatin}"/></td>
                    <td><c:choose><c:when test="${row.node.rankLevel eq 'KINGDOM'}">界</c:when><c:when test="${row.node.rankLevel eq 'PHYLUM'}">门</c:when><c:when test="${row.node.rankLevel eq 'CLASS'}">纲</c:when><c:when test="${row.node.rankLevel eq 'ORDER'}">目</c:when><c:when test="${row.node.rankLevel eq 'FAMILY'}">科</c:when><c:when test="${row.node.rankLevel eq 'GENUS'}">属</c:when><c:when test="${row.node.rankLevel eq 'SPECIES'}">种</c:when><c:otherwise><c:out value="${row.node.rankLevel}"/></c:otherwise></c:choose></td>
                    <td>
                        <a class="sz-button" href="${ctx}/admin/taxon/manage?addParent=${row.node.id}">新增子级</a>
                        <a class="sz-button" href="${ctx}/admin/taxon/manage?rename=${row.node.id}">重命名</a>
                        <form method="post" action="${ctx}/admin/taxon/${row.node.id}/delete" style="display:inline"
                              onsubmit="return confirm('确认删除该分类？');">
                            <button type="submit" class="sz-button sz-button-danger">删除</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</section>
