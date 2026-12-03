package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.species.FavoriteRow;
import com.bjfu.senzhi.entity.Species;
import com.bjfu.senzhi.entity.SpeciesFavorite;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.SpeciesMapper;
import com.bjfu.senzhi.service.SpeciesService;
import com.bjfu.senzhi.service.TaxonService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class SpeciesServiceImpl implements SpeciesService {

    @Autowired
    private SpeciesMapper speciesMapper;

    @Autowired
    private TaxonService taxonService;

    @Override
    public PageResult<Species> page(String keyword, String category, Long taxonNodeId, PageQuery query) {
        String kw = normalizeKeyword(keyword);
        List<Long> taxonLeafIds = null;
        if (taxonNodeId != null) {
            // 分类树无闭包表：子树叶节点集合 = 该节点子树内挂 species 的节点 id
            taxonLeafIds = descendantSpeciesLeafIds(taxonNodeId);
            if (taxonLeafIds.isEmpty()) {
                return new PageResult<Species>(0, query.getPageNum(), query.getPageSize(),
                        new ArrayList<Species>());
            }
        }
        long total = speciesMapper.countPage(kw, category, taxonLeafIds);
        List<Species> list = (total == 0) ? new ArrayList<Species>()
                : speciesMapper.selectPage(kw, category, taxonLeafIds, query.getOffset(), query.getPageSize());
        return PageResult.of(total, query, list);
    }

    @Override
    public Species detail(Long speciesId) {
        if (speciesId == null || speciesId <= 0) {
            throw new BizException(422, "无效的物种 ID");
        }
        Species species = speciesMapper.selectPublicById(speciesId);
        if (species == null) {
            throw new BizException(404, "物种不存在或未发布");
        }
        return species;
    }

    @Override
    public List<Species> findTop(int limit) {
        int cap = (limit <= 0 || limit > 50) ? 6 : limit;
        return speciesMapper.selectTop(cap);
    }

    @Override
    public long countByCategory(String category) {
        return speciesMapper.countByCategory(category);
    }

    @Override
    public long count() {
        return speciesMapper.countAll();
    }

    @Override
    @Transactional
    public boolean toggleFavorite(Long userId, Long speciesId) {
        if (userId == null || userId <= 0) {
            throw new BizException(401, "请先登录");
        }
        Species species = speciesMapper.selectPublicById(speciesId);
        if (species == null) {
            throw new BizException(404, "物种不存在或未发布");
        }
        SpeciesFavorite existing = speciesMapper.selectFavorite(userId, speciesId);
        if (existing == null) {
            speciesMapper.insertFavorite(userId, speciesId);
            return true;
        }
        if (existing.getDeleted() != null && existing.getDeleted() == 1) {
            speciesMapper.restoreFavorite(userId, speciesId);
            return true;
        }
        speciesMapper.cancelFavorite(userId, speciesId);
        return false;
    }

    @Override
    public boolean isFavorited(Long userId, Long speciesId) {
        if (userId == null || userId <= 0) {
            return false;
        }
        SpeciesFavorite existing = speciesMapper.selectFavorite(userId, speciesId);
        return existing != null && existing.getDeleted() != null && existing.getDeleted() == 0;
    }

    @Override
    public PageResult<FavoriteRow> pageFavorites(Long userId, PageQuery query) {
        if (userId == null || userId <= 0) {
            throw new BizException(401, "请先登录");
        }
        long total = speciesMapper.countFavorites(userId);
        List<FavoriteRow> list = (total == 0) ? new ArrayList<FavoriteRow>()
                : speciesMapper.selectFavoritesPage(userId, query.getOffset(), query.getPageSize());
        return PageResult.of(total, query, list);
    }

    /* ---------- 私有辅助 ---------- */

    private String normalizeKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }
        String trimmed = keyword.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * 子树内挂接物种的节点 id 集合。
     * 分类树无闭包表：一次取全量节点（118 小表）建父子索引，
     * 从目标节点 BFS 收集子树 id；species.taxon_node_id 只指向种级叶节点，
     * 因此 IN (子树 id) 即"该分类下的全部物种"。
     */
    private List<Long> descendantSpeciesLeafIds(Long taxonNodeId) {
        List<com.bjfu.senzhi.entity.TaxonNode> all = taxonService.allNodes();
        Map<Long, List<Long>> childrenIndex = new java.util.HashMap<Long, List<Long>>();
        for (com.bjfu.senzhi.entity.TaxonNode node : all) {
            if (node.getParentId() == null) {
                continue;
            }
            List<Long> children = childrenIndex.get(node.getParentId());
            if (children == null) {
                children = new ArrayList<Long>();
                childrenIndex.put(node.getParentId(), children);
            }
            children.add(node.getId());
        }
        List<Long> subtree = new ArrayList<Long>();
        java.util.Set<Long> visited = new java.util.HashSet<Long>();
        List<Long> queue = new ArrayList<Long>();
        queue.add(taxonNodeId);
        while (!queue.isEmpty()) {
            Long current = queue.remove(queue.size() - 1);
            if (!visited.add(current)) {
                continue; // 脏数据成环保护
            }
            subtree.add(current);
            List<Long> children = childrenIndex.get(current);
            if (children != null) {
                queue.addAll(children);
            }
        }
        return subtree;
    }
}
