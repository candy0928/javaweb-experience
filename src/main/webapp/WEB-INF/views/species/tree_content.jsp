<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 片段1：分类树（成员4 交付；URL：/species/list?fragment=tree） --%>
<div class="sz-taxonomy-heading">
    <p class="sz-eyebrow">探索物种</p>
    <h2>生物分类目录</h2>
    <p class="sz-count">共 <c:out value="${empty speciesTotal ? 0 : speciesTotal}"/> 个物种 ·
        <c:out value="${empty taxonTotal ? 0 : taxonTotal}"/> 个分类节点</p>
</div>
${treeHtml}
