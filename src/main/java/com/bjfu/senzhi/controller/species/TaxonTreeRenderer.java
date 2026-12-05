package com.bjfu.senzhi.controller.species;

import com.bjfu.senzhi.entity.TaxonNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 图鉴左树 HTML 渲染器（成员4）。
 *
 * <p>分类树 118 节点、七级深度，JSP 递归困难，改由服务端拼装嵌套 details/summary。
 * 生成的结构供两套交互共用：
 * <ul>
 *   <li>无 JS：每个节点都是真实链接（/species/list?taxonId=N、/species/N），直接可点</li>
 *   <li>成员3 master-detail.js：节点带 data-fragment-url（右栏片段地址）与
 *       data-atlas-category / data-atlas-species 属性，可换成局部刷新</li>
 * </ul>
 * 所有名称输出前做 HTML 转义。</p>
 */
final class TaxonTreeRenderer {

    private TaxonTreeRenderer() {
    }

    /**
     * 渲染整棵左树。
     *
     * @param nodes              全量有效节点（含植物/动物两棵树）
     * @param speciesCountByNode 各节点子树物种数（"银杏科 1 种"计数）
     * @param ctx                应用上下文路径
     * @param selectedTaxonId    当前选中的分类节点（null=未选）；选中路径自动展开
     * @param selectedSpeciesId  当前选中的物种叶节点（null=未选）
     */
    static String render(List<TaxonNode> nodes, Map<Long, Long> speciesCountByNode, String ctx,
                         Long selectedTaxonId, Long selectedSpeciesId) {
        Map<Long, List<TaxonNode>> childrenIndex = new HashMap<Long, List<TaxonNode>>();
        List<TaxonNode> roots = new ArrayList<TaxonNode>();
        Map<Long, TaxonNode> byId = new HashMap<Long, TaxonNode>();
        for (TaxonNode node : nodes) {
            byId.put(node.getId(), node);
            if (node.getParentId() == null) {
                roots.add(node);
            } else {
                List<TaxonNode> children = childrenIndex.get(node.getParentId());
                if (children == null) {
                    children = new ArrayList<TaxonNode>();
                    childrenIndex.put(node.getParentId(), children);
                }
                children.add(node);
            }
        }
        Set<Long> openPath = openPathOf(byId, selectedTaxonId, selectedSpeciesId);
        StringBuilder html = new StringBuilder(64 * 1024);
        html.append("<nav class=\"sz-taxonomy-tree\" aria-label=\"生物分类目录\" data-atlas-tree>");
        for (TaxonNode root : roots) {
            renderNode(html, root, childrenIndex, speciesCountByNode, ctx,
                    selectedTaxonId, selectedSpeciesId, openPath, 0);
        }
        html.append("</nav>");
        return html.toString();
    }

    private static void renderNode(StringBuilder html, TaxonNode node,
                                   Map<Long, List<TaxonNode>> childrenIndex,
                                   Map<Long, Long> speciesCountByNode, String ctx,
                                   Long selectedTaxonId, Long selectedSpeciesId,
                                   Set<Long> openPath, int depth) {
        List<TaxonNode> children = childrenIndex.get(node.getId());
        boolean selected = node.getId().equals(selectedTaxonId)
                || (node.getSpeciesId() != null && node.getSpeciesId().equals(selectedSpeciesId));
        String activeClass = selected ? " is-active" : "";
        if (children == null || children.isEmpty()) {
            // 叶节点（种级）：跳物种详情
            String href = (node.getSpeciesId() == null)
                    ? ctx + "/species/list?taxonId=" + node.getId()
                    : ctx + "/species/" + node.getSpeciesId();
            String fragmentUrl = (node.getSpeciesId() == null)
                    ? ctx + "/species/list?taxonId=" + node.getId() + "&fragment=1"
                    : ctx + "/species/" + node.getSpeciesId() + "?fragment=1";
            html.append("<a class=\"sz-taxon-leaf").append(activeClass).append("\" href=\"")
                    .append(href).append("\" data-fragment-url=\"").append(fragmentUrl).append("\"")
                    .append(" data-atlas-species=\"").append(node.getSpeciesId()).append("\"")
                    .append(" data-taxon-id=\"").append(node.getId()).append("\"");
            if (selected) {
                html.append(" aria-current=\"page\"");
            }
            html.append("><span>").append(escape(node.getNameCn()))
                    .append("</span><span class=\"sz-taxonomy-rank\">")
                    .append(escape(node.getRankLabel())).append("</span></a>");
            return;
        }
        // 非叶节点：点击进该分类的物种列表
        boolean open = openPath.contains(node.getId());
        String href = ctx + "/species/list?taxonId=" + node.getId();
        String fragmentUrl = href + "&fragment=1";
        Long count = speciesCountByNode.get(node.getId());
        html.append("<details").append(open ? " open" : "")
                .append(" data-taxon-id=\"").append(node.getId()).append("\"")
                .append(" data-rank=\"").append(escape(node.getRankLevel())).append("\">")
                .append("<summary><a class=\"sz-taxon-link").append(activeClass).append("\" href=\"")
                .append(href).append("\" data-fragment-url=\"").append(fragmentUrl).append("\"")
                .append(" data-atlas-category=\"").append(node.getId()).append("\"")
                .append(" data-taxon-id=\"").append(node.getId()).append("\">")
                .append(escape(node.getNameCn())).append("</a>")
                .append("<span class=\"sz-taxonomy-rank\">").append(escape(node.getRankLabel()))
                .append("</span>");
        if (count != null && count > 0) {
            html.append("<span class=\"sz-taxonomy-count\">").append(count).append(" 种</span>");
        }
        html.append("</summary>");
        for (TaxonNode child : children) {
            renderNode(html, child, childrenIndex, speciesCountByNode, ctx,
                    selectedTaxonId, selectedSpeciesId, openPath, depth + 1);
        }
        html.append("</details>");
    }

    /** 需要展开的节点：选中分类（或选中物种叶）到根的整条路径 */
    private static Set<Long> openPathOf(Map<Long, TaxonNode> byId,
                                        Long selectedTaxonId, Long selectedSpeciesId) {
        Set<Long> path = new HashSet<Long>();
        TaxonNode start = null;
        if (selectedTaxonId != null) {
            start = byId.get(selectedTaxonId);
        }
        if (start == null && selectedSpeciesId != null) {
            // 从物种叶节点（taxon_node.species_id）反查
            for (TaxonNode node : byId.values()) {
                if (selectedSpeciesId.equals(node.getSpeciesId())) {
                    start = node;
                    break;
                }
            }
        }
        Set<Long> visited = new HashSet<Long>();
        TaxonNode current = start;
        while (current != null && visited.add(current.getId())) {
            path.add(current.getId());
            current = (current.getParentId() == null) ? null : byId.get(current.getParentId());
        }
        return path;
    }

    private static String escape(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '&':
                    sb.append("&amp;");
                    break;
                default:
                    sb.append(c);
            }
        }
        return sb.toString();
    }
}
