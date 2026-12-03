package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.species.TaxonNodeView;
import com.bjfu.senzhi.entity.TaxonNode;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.SpeciesMapper;
import com.bjfu.senzhi.mapper.TaxonMapper;
import com.bjfu.senzhi.service.TaxonService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class TaxonServiceImpl implements TaxonService {

    @Autowired
    private TaxonMapper taxonMapper;

    @Autowired
    private SpeciesMapper speciesMapper;

    @Override
    public List<TaxonNodeView> children(Long parentId) {
        // parentId 为空：返回两大树的根节点（植物界 / 动物界）
        Map<Long, List<TaxonNode>> index = childrenIndex();
        List<TaxonNode> children;
        if (parentId == null) {
            children = new ArrayList<TaxonNode>();
            for (TaxonNode node : taxonMapper.selectAll()) {
                if (node.getParentId() == null) {
                    children.add(node);
                }
            }
        } else {
            TaxonNode parent = taxonMapper.selectById(parentId);
            if (parent == null) {
                throw new BizException(404, "分类节点不存在");
            }
            children = taxonMapper.selectChildren(parentId);
        }
        Map<Long, Long> speciesCount = speciesCountByNode();
        List<TaxonNodeView> views = new ArrayList<TaxonNodeView>();
        for (TaxonNode child : children) {
            List<TaxonNode> grandChildren = index.get(child.getId());
            long count = speciesCount.containsKey(child.getId())
                    ? speciesCount.get(child.getId()) : 0L;
            views.add(new TaxonNodeView(child, grandChildren == null ? 0 : grandChildren.size(), count));
        }
        return views;
    }

    @Override
    public List<TaxonNode> pathOf(Long nodeId) {
        Map<Long, TaxonNode> byId = nodeIndex();
        List<TaxonNode> path = new ArrayList<TaxonNode>();
        TaxonNode current = (nodeId == null) ? null : byId.get(nodeId);
        Set<Long> visited = new HashSet<Long>(); // 防脏数据成环：向上最多走一遍
        while (current != null) {
            if (!visited.add(current.getId())) {
                break;
            }
            path.add(current);
            current = (current.getParentId() == null) ? null : byId.get(current.getParentId());
        }
        return path; // 叶 → 根
    }

    @Override
    public List<TaxonNodeView> search(String keyword, int limit) {
        List<TaxonNodeView> views = new ArrayList<TaxonNodeView>();
        if (keyword == null || keyword.trim().isEmpty()) {
            return views;
        }
        int cap = (limit <= 0 || limit > 100) ? 20 : limit;
        Map<Long, List<TaxonNode>> index = childrenIndex();
        Map<Long, Long> speciesCount = speciesCountByNode();
        for (TaxonNode node : taxonMapper.selectByNamePage(keyword.trim(), cap)) {
            List<TaxonNode> children = index.get(node.getId());
            long count = speciesCount.containsKey(node.getId())
                    ? speciesCount.get(node.getId()) : 0L;
            views.add(new TaxonNodeView(node, children == null ? 0 : children.size(), count));
        }
        return views;
    }

    @Override
    public long childSpeciesCount(Long nodeId) {
        Map<Long, Long> speciesCount = speciesCountByNode();
        Long direct = (nodeId == null) ? null : speciesCount.get(nodeId);
        return (direct == null) ? 0L : direct;
    }

    @Override
    public List<TaxonNode> allNodes() {
        return taxonMapper.selectAll();
    }

    @Override
    public long count() {
        return taxonMapper.countAll();
    }

    @Override
    public Map<Long, Long> speciesCountByNode() {
        return speciesCountByNodeInternal();
    }

    /* ---------- 私有辅助 ---------- */

    private Map<Long, TaxonNode> nodeIndex() {
        Map<Long, TaxonNode> byId = new HashMap<Long, TaxonNode>();
        for (TaxonNode node : taxonMapper.selectAll()) {
            byId.put(node.getId(), node);
        }
        return byId;
    }

    private Map<Long, List<TaxonNode>> childrenIndex() {
        Map<Long, List<TaxonNode>> index = new HashMap<Long, List<TaxonNode>>();
        for (TaxonNode node : taxonMapper.selectAll()) {
            if (node.getParentId() == null) {
                continue;
            }
            List<TaxonNode> list = index.get(node.getParentId());
            if (list == null) {
                list = new ArrayList<TaxonNode>();
                index.put(node.getParentId(), list);
            }
            list.add(node);
        }
        return index;
    }

    /**
     * 各节点（含子树聚合）的已发布物种数：
     * 种级叶节点直接计数，然后沿祖先链逐级累加，一次全表查询完成。
     */
    private Map<Long, Long> speciesCountByNodeInternal() {
        Map<Long, TaxonNode> byId = nodeIndex();
        Map<Long, Long> result = new HashMap<Long, Long>();
        for (Map<String, Object> row : speciesMapper.selectLeafSpeciesCounts()) {
            Long leafId = ((Number) row.get("taxonNodeId")).longValue();
            long cnt = ((Number) row.get("cnt")).longValue();
            TaxonNode current = byId.get(leafId);
            Set<Long> visited = new HashSet<Long>();
            while (current != null) {
                if (!visited.add(current.getId())) {
                    break; // 脏数据成环保护
                }
                Long prev = result.get(current.getId());
                result.put(current.getId(), (prev == null ? 0L : prev) + cnt);
                current = (current.getParentId() == null) ? null : byId.get(current.getParentId());
            }
        }
        return result;
    }
}
