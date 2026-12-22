package com.bjfu.senzhi.controller.species;

import com.bjfu.senzhi.dto.species.KnowledgeRelationView;
import com.bjfu.senzhi.entity.Species;

import java.util.List;

/**
 * 物种知识关系图渲染器（成员4，2026-12-05，对应测试 P2 卡点）。
 *
 * <p>纯服务端 SVG，不写 JS：中心节点 = 当前物种，卫星节点 = 关系对端，
 * 边上标注关系类型中文。节点可点：</p>
 * <ul>
 *   <li>SPECIES 节点 → 物种详情 /species/{id}（游客可看）</li>
 *   <li>OBSERVATION 节点 → 公开观察列表 /observations（游客可看；
 *       公开观察列表路由待组长/成员8 开放后切换）</li>
 *   <li>ENTITY 节点 → 知识条目公开页 /knowledge/{id}（游客可看，
 *       2026-12-14 改：公开知识详情页已存在，节点全部可点）</li>
 * </ul>
 *
 * <p>布局：椭圆环绕（viewBox 640x320，宽度自适应容器）；单物种卫星节点
 * 上限 12 个，超出截断（当前数据每物种最多 3 条，富余）。</p>
 */
final class KnowledgeGraphRenderer {

    private static final int CENTER_X = 320;
    private static final int CENTER_Y = 160;
    private static final int RADIUS_X = 230;
    private static final int RADIUS_Y = 110;
    private static final int NODE_W = 116;
    private static final int NODE_H = 36;
    private static final int MAX_NODES = 12;

    private KnowledgeGraphRenderer() {
    }

    /** 物种为行文中心的关系图；relations 为空返回 null（页面不渲染图谱区） */
    static String render(Species center, List<KnowledgeRelationView> relations, String ctx) {
        if (center == null || relations == null || relations.isEmpty()) {
            return null;
        }
        // 只取与中心物种有关联的对端，且限流
        StringBuilder svg = new StringBuilder(8 * 1024);
        svg.append("<svg class=\"sz-graph\" viewBox=\"0 0 640 320\" role=\"img\"")
           .append(" aria-label=\"").append(escape(center.getNameCn())).append(" 知识关系图\">");
        int shown = 0;
        for (KnowledgeRelationView rel : relations) {
            if (shown >= MAX_NODES) {
                break;
            }
            String sideType;
            Long sideId;
            String sideName;
            if ("SPECIES".equals(rel.getSubjectType())
                    && center.getId().equals(rel.getSubjectRefId())) {
                sideType = rel.getObjectType();
                sideId = rel.getObjectRefId();
                sideName = rel.getObjectName();
            } else {
                sideType = rel.getSubjectType();
                sideId = rel.getSubjectRefId();
                sideName = rel.getSubjectName();
            }
            double angle = -Math.PI / 2 + 2 * Math.PI * shown / Math.max(1, Math.min(relations.size(), MAX_NODES));
            int x = (int) (CENTER_X + RADIUS_X * Math.cos(angle));
            int y = (int) (CENTER_Y + RADIUS_Y * Math.sin(angle));
            appendEdge(svg, CENTER_X, CENTER_Y, x, y, rel.getRelationTypeLabel());
            appendNode(svg, x, y, sideType, sideId, sideName, ctx, false, center.getId());
            shown++;
        }
        appendNode(svg, CENTER_X, CENTER_Y, "SPECIES", center.getId(), center.getNameCn(), ctx, true, center.getId());
        svg.append("</svg>");
        return svg.toString();
    }

    private static void appendEdge(StringBuilder svg, int x1, int y1, int x2, int y2, String label) {
        svg.append("<line class=\"sz-graph-edge\" x1=\"").append(x1).append("\" y1=\"").append(y1)
           .append("\" x2=\"").append(x2).append("\" y2=\"").append(y2).append("\"/>");
        int mx = (x1 + x2) / 2;
        int my = (y1 + y2) / 2;
        svg.append("<text class=\"sz-graph-edge-label\" x=\"").append(mx).append("\" y=\"")
           .append(my - 6).append("\" text-anchor=\"middle\">")
           .append(escape(label)).append("</text>");
    }

    private static void appendNode(StringBuilder svg, int x, int y, String type, Long id,
                                   String name, String ctx, boolean isCenter, Long centerSpeciesId) {
        String label = (name == null || name.isEmpty()) ? "（已删除/未知）" : name;
        int left = x - NODE_W / 2;
        int top = y - NODE_H / 2;
        String href = null;
        String hint = null;
        if (!isCenter) {
            if ("SPECIES".equals(type)) {
                href = ctx + "/species/" + id;
                hint = "查看物种详情";
            } else if ("OBSERVATION".equals(type)) {
                // 公开观察列表（游客可看；只含 APPROVED + PUBLIC，隐藏精确坐标）
                href = ctx + "/observations?speciesId=" + centerSpeciesId;
                hint = "查看公开观察列表";
            } else if ("ENTITY".equals(type)) {
                // 知识条目公开页（游客可看；点击知识点查看详情）
                href = ctx + "/knowledge/" + id;
                hint = "查看知识详情";
            }
        }
        if (href != null) {
            svg.append("<a class=\"sz-graph-link\" href=\"").append(href).append("\">");
        }
        svg.append("<g class=\"sz-graph-node ").append(nodeClass(type, isCenter)).append("\"")
           .append(" transform=\"translate(").append(left).append(",").append(top).append(")\"");
        if (hint != null) {
            svg.append(" data-node-type=\"").append(type).append("\" data-node-id=\"").append(id)
               .append("\"").append(" aria-label=\"").append(escape(hint)).append("\"");
        }
        svg.append(">");
        svg.append("<rect width=\"").append(NODE_W).append("\" height=\"").append(NODE_H)
           .append("\" rx=\"10\"/>");
        // 标签最多两行，每行最多 7 个字符（中文名友好）
        String l1 = label;
        String l2 = null;
        if (label.length() > 7) {
            l1 = label.substring(0, 7);
            l2 = label.substring(7, Math.min(label.length(), 14));
        }
        if (l2 == null) {
            svg.append("<text x=\"").append(NODE_W / 2).append("\" y=\"").append(NODE_H / 2 + 5)
               .append("\" text-anchor=\"middle\">").append(escape(l1)).append("</text>");
        } else {
            svg.append("<text x=\"").append(NODE_W / 2).append("\" y=\"").append(15)
               .append("\" text-anchor=\"middle\">").append(escape(l1)).append("</text>")
               .append("<text x=\"").append(NODE_W / 2).append("\" y=\"").append(29)
               .append("\" text-anchor=\"middle\">").append(escape(l2)).append("</text>");
        }
        svg.append("</g>");
        if (href != null) {
            svg.append("</a>");
        }
    }

    private static String nodeClass(String type, boolean isCenter) {
        if (isCenter) {
            return "sz-graph-node-center";
        }
        if ("SPECIES".equals(type)) {
            return "sz-graph-node-species";
        }
        if ("OBSERVATION".equals(type)) {
            return "sz-graph-node-observation";
        }
        return "sz-graph-node-entity";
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
