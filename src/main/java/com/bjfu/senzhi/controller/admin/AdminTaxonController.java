package com.bjfu.senzhi.controller.admin;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.entity.TaxonNode;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.mapper.TaxonMapper;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 分类目录维护（任务书 8(1) 基础资料）。
 *
 * <p>树形展示界—门—纲—目—科—属—种，支持新增子级、重命名、删除。
 * 删除保护：有直接子节点或下挂物种时拒绝，避免图鉴断链。</p>
 */
@Controller
public class AdminTaxonController {

    private static final String PERM = "SPECIES_MANAGE";

    @Autowired
    private TaxonMapper taxonMapper;

    @Autowired
    private RoleService roleService;

    @GetMapping("/admin/taxon/manage")
    public String page(@RequestParam(value = "addParent", required = false) Long addParent,
                       @RequestParam(value = "rename", required = false) Long rename,
                       Model model) {
        requirePerm();
        List<TaxonNode> all = taxonMapper.selectAll();
        List<Map<String, Object>> rows = flatten(all);
        model.addAttribute("rows", rows);
        model.addAttribute("total", all.size());
        model.addAttribute("addParent", addParent);
        model.addAttribute("renameNode", rename == null ? null : find(all, rename));
        java.util.List<String[]> ranks = new ArrayList<String[]>();
        ranks.add(new String[]{"KINGDOM", "界"});
        ranks.add(new String[]{"PHYLUM", "门"});
        ranks.add(new String[]{"CLASS", "纲"});
        ranks.add(new String[]{"ORDER", "目"});
        ranks.add(new String[]{"FAMILY", "科"});
        ranks.add(new String[]{"GENUS", "属"});
        ranks.add(new String[]{"SPECIES", "种"});
        model.addAttribute("rankOptions", ranks);
        model.addAttribute("treeOptions", options(all));
        return "admin/taxon_manage";
    }

    @PostMapping("/admin/taxon/add")
    public String add(@RequestParam(value = "parentId", required = false) Long parentId,
                      @RequestParam("nameCn") String nameCn,
                      @RequestParam(value = "nameLatin", required = false) String nameLatin,
                      @RequestParam(value = "rankLevel", required = false) String rankLevel,
                      RedirectAttributes ra) {
        requirePerm();
        String cn = trim(nameCn);
        if (cn == null) {
            ra.addFlashAttribute("errMsg", "分类名称不能为空");
            return "redirect:/admin/taxon/manage";
        }
        String rank = trim(rankLevel);
        if (rank == null) rank = "FAMILY";
        String rootType = "PLANT";
        Integer sort = taxonMapper.maxSort(parentId);
        if (parentId != null) {
            TaxonNode parent = taxonMapper.selectById(parentId);
            if (parent == null) {
                ra.addFlashAttribute("errMsg", "上级分类不存在");
                return "redirect:/admin/taxon/manage";
            }
            rootType = parent.getRootType();
        }
        TaxonNode node = new TaxonNode();
        node.setParentId(parentId);
        node.setNameCn(cn);
        node.setNameLatin(trim(nameLatin));
        node.setRankLevel(rank);
        node.setRootType(rootType);
        node.setSource("后台维护");
        node.setSortNo(sort == null ? 0 : sort + 1);
        taxonMapper.insertNode(node);
        ra.addFlashAttribute("okMsg", "已新增分类：" + cn);
        return "redirect:/admin/taxon/manage";
    }

    @PostMapping("/admin/taxon/{id}/rename")
    public String rename(@PathVariable("id") Long id,
                         @RequestParam("nameCn") String nameCn,
                         @RequestParam(value = "nameLatin", required = false) String nameLatin,
                         RedirectAttributes ra) {
        requirePerm();
        TaxonNode node = taxonMapper.selectById(id);
        if (node == null) {
            ra.addFlashAttribute("errMsg", "分类不存在");
            return "redirect:/admin/taxon/manage";
        }
        String cn = trim(nameCn);
        if (cn == null) {
            ra.addFlashAttribute("errMsg", "分类名称不能为空");
            return "redirect:/admin/taxon/manage";
        }
        taxonMapper.updateName(id, cn, trim(nameLatin));
        ra.addFlashAttribute("okMsg", "已保存分类：" + cn);
        return "redirect:/admin/taxon/manage";
    }

    @PostMapping("/admin/taxon/{id}/delete")
    public String delete(@PathVariable("id") Long id, RedirectAttributes ra) {
        requirePerm();
        TaxonNode node = taxonMapper.selectById(id);
        if (node == null) {
            ra.addFlashAttribute("errMsg", "分类不存在");
            return "redirect:/admin/taxon/manage";
        }
        if (taxonMapper.countChildren(id) > 0) {
            ra.addFlashAttribute("errMsg", "该分类下还有子分类，请先处理子节点");
            return "redirect:/admin/taxon/manage";
        }
        if (taxonMapper.countSpecies(id) > 0) {
            ra.addFlashAttribute("errMsg", "该分类下还关联着物种，不能删除");
            return "redirect:/admin/taxon/manage";
        }
        taxonMapper.softDelete(id);
        ra.addFlashAttribute("okMsg", "已删除分类：" + node.getNameCn());
        return "redirect:/admin/taxon/manage";
    }

    /** 分类批量删除（逐个校验子节点与关联物种） */
    @PostMapping("/admin/taxon/batchDelete")
    @org.springframework.web.bind.annotation.ResponseBody
    public com.bjfu.senzhi.dto.Result<DeleteResult> batchDelete(
            @RequestParam(value = "ids[]", required = false) java.util.List<Long> ids) {
        requirePerm();
        if (ids == null || ids.isEmpty()) throw new BizException(422, "请选择要删除的分类");
        if (ids.size() > 200) throw new BizException(422, "一次最多删除 200 条");
        DeleteResult result = DeleteResult.empty();
        for (Long id : ids) {
            TaxonNode node = taxonMapper.selectById(id);
            if (node == null) { result.fail(id, "分类不存在"); continue; }
            if (taxonMapper.countChildren(id) > 0) { result.fail(id, "该分类下还有子分类"); continue; }
            if (taxonMapper.countSpecies(id) > 0) { result.fail(id, "该分类关联着物种"); continue; }
            taxonMapper.softDelete(id);
            result.ok();
        }
        return com.bjfu.senzhi.dto.Result.ok(result);
    }

    /* ================= 内部工具 ================= */

    private List<Map<String, Object>> flatten(List<TaxonNode> all) {
        Map<Long, List<TaxonNode>> byParent = new LinkedHashMap<Long, List<TaxonNode>>();
        List<TaxonNode> roots = new ArrayList<TaxonNode>();
        for (TaxonNode n : all) {
            if (n.getParentId() == null) roots.add(n);
            else {
                List<TaxonNode> list = byParent.get(n.getParentId());
                if (list == null) { list = new ArrayList<TaxonNode>(); byParent.put(n.getParentId(), list); }
                list.add(n);
            }
        }
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        for (TaxonNode root : roots) walk(root, 0, byParent, rows);
        return rows;
    }

    private void walk(TaxonNode node, int depth, Map<Long, List<TaxonNode>> byParent, List<Map<String, Object>> rows) {
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("node", node);
        row.put("depth", depth);
        rows.add(row);
        List<TaxonNode> children = byParent.get(node.getId());
        if (children != null) for (TaxonNode c : children) walk(c, depth + 1, byParent, rows);
    }

    private List<TaxonNode> options(List<TaxonNode> all) {
        return all;
    }

    private TaxonNode find(List<TaxonNode> all, Long id) {
        for (TaxonNode n : all) if (n.getId().equals(id)) return n;
        return null;
    }

    private String trim(String v) {
        return v == null || v.trim().isEmpty() ? null : v.trim();
    }

    private SysUser requirePerm() {
        SysUser me = CurrentUser.get();
        if (me == null) throw new BizException(401, "登录已失效，请重新登录");
        if (!roleService.hasFunc(me.getId(), PERM)) {
            throw new BizException(403, "没有权限维护分类目录（缺少 " + PERM + "）");
        }
        return me;
    }
}
