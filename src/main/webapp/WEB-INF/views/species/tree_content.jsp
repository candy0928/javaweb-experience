<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 片段1：分类树（成员4 交付；URL：/species/list?fragment=tree）
     2026-12-05 组长调整：默认展开两级、加节点搜索、空态与操作提示，避免左栏只有两行显得空。 --%>
<div class="sz-taxonomy-heading">
    <p class="sz-eyebrow">探索物种</p>
    <h2>生物分类目录</h2>
    <p class="sz-count">共 <c:out value="${empty speciesTotal ? 0 : speciesTotal}"/> 个物种 ·
        <c:out value="${empty taxonTotal ? 0 : taxonTotal}"/> 个分类节点</p>
</div>

<div class="sz-taxonomy-tools">
    <label class="sz-taxonomy-search">
        <span class="sr-only">按分类名筛选</span>
        <input type="search" placeholder="输入分类名筛选，如 银杏科" data-taxon-filter autocomplete="off">
    </label>
    <div class="sz-taxonomy-toolbar">
        <button type="button" class="sz-text-link" data-taxon-expand>展开全部</button>
        <span aria-hidden="true">·</span>
        <button type="button" class="sz-text-link" data-taxon-collapse>收起</button>
    </div>
</div>

${treeHtml}

<p class="sz-taxonomy-hint">点击分类名可按该分类筛选物种；点击箭头展开下级。</p>

<script>
    (function () {
        var tree = document.querySelector('[data-atlas-tree]');
        if (!tree) { return; }
        var rootItems = tree.querySelectorAll(':scope > details');

        // 默认展开两级：进来就能看到"门/纲"，不是孤零零两个"界"
        for (var i = 0; i < rootItems.length; i++) {
            rootItems[i].open = true;
            var second = rootItems[i].querySelectorAll(':scope > details');
            for (var j = 0; j < second.length; j++) { second[j].open = true; }
        }

        // 展开 / 收起
        var expandAll = document.querySelector('[data-taxon-expand]');
        var collapseAll = document.querySelector('[data-taxon-collapse]');
        if (expandAll) {
            expandAll.addEventListener('click', function () {
                tree.querySelectorAll('details').forEach(function (d) { d.open = true; });
            });
        }
        if (collapseAll) {
            collapseAll.addEventListener('click', function () {
                tree.querySelectorAll('details').forEach(function (d) { d.open = false; });
            });
        }

        // 按分类名过滤：命中节点及其祖先保留，其余隐藏
        var filter = document.querySelector('[data-taxon-filter]');
        if (filter) {
            filter.addEventListener('input', function () {
                var q = this.value.trim().toLowerCase();
                var items = tree.querySelectorAll('details');
                items.forEach(function (d) {
                    d.dataset.taxonFiltered = '';
                    d.hidden = false;
                });
                if (!q) { return; }
                items.forEach(function (d) {
                    var text = (d.querySelector(':scope > summary') || {}).textContent || '';
                    var hit = text.toLowerCase().indexOf(q) >= 0;
                    d.hidden = !hit && !hasMatchingChild(d, q);
                    if (!d.hidden) { d.open = true; }
                });
            });
        }

        function hasMatchingChild(detail, q) {
            var children = detail.querySelectorAll('details');
            for (var i = 0; i < children.length; i++) {
                var summary = children[i].querySelector(':scope > summary');
                if (summary && summary.textContent.toLowerCase().indexOf(q) >= 0) { return true; }
            }
            return false;
        }
    })();
</script>
