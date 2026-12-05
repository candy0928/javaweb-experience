package com.bjfu.senzhi.controller.admin;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import com.bjfu.senzhi.entity.Species;
import com.bjfu.senzhi.service.admin.SpeciesAdminService;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 基础资料与内容维护（任务书 8(1)）。
 *
 * <p><b>当前为占位页</b>：五个入口与权限已经接好，具体列表/编辑由后续负责人实现，
 * 各自替换 content 视图即可，互不影响。</p>
 *
 * <p>权限位：物种资料 / 分类目录 / 知识关系 → SPECIES_MANAGE；
 * 科普内容 / 公告 → CONTENT_PUBLISH。系统管理员与超管持有。</p>
 */
@Controller
public class AdminContentController {

    private static final String PERM_SPECIES = "SPECIES_MANAGE";
    private static final String PERM_CONTENT = "CONTENT_PUBLISH";

    @Autowired
    private RoleService roleService;

    @Autowired
    private SpeciesAdminService speciesAdminService;

    @GetMapping("/admin/species/manage")
    public String species(@RequestParam(value = "keyword", required = false) String keyword,
                          @RequestParam(value = "category", required = false) String category,
                          @RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                          Model model) {
        requirePerm(PERM_SPECIES);
        String kw = blank(keyword);
        String cat = blank(category);
        SpeciesAdminService.SpeciessPage page = speciesAdminService.page(kw, cat, pageNum, 20);
        model.addAttribute("pageTitle", "物种资料");
        model.addAttribute("pageDesc", "维护物种的中文名、学名、保护级别、生境与形态、资料来源；保存后前台图鉴立即生效。");
        model.addAttribute("pagePerm", PERM_SPECIES);
        model.addAttribute("rows", page.getList());
        model.addAttribute("total", page.getTotal());
        model.addAttribute("pageNum", pageNum < 1 ? 1 : pageNum);
        model.addAttribute("pageSize", 20);
        model.addAttribute("keyword", kw);
        model.addAttribute("category", cat);
        model.addAttribute("categories", StatusDict.options(StatusDict.SPECIES_CATEGORY));
        return "admin/species_manage";
    }

    @GetMapping("/admin/species/edit")
    public String speciesEdit(@RequestParam("id") Long id, Model model) {
        requirePerm(PERM_SPECIES);
        System.out.print("");   // 保持与列表页相同的权限语义
        model.addAttribute("pageTitle", "编辑物种资料");
        model.addAttribute("pageDesc", "保存后前台图鉴与该物种详情页立即生效。");
        model.addAttribute("pagePerm", PERM_SPECIES);
        model.addAttribute("species", speciesAdminService.detail(id));
        model.addAttribute("protectionOptions", StatusDict.options(StatusDict.PROTECTION_LEVEL));
        return "admin/species_edit";
    }

    @PostMapping("/admin/species/save")
    public String speciesSave(@RequestParam("id") Long id,
                              @RequestParam(value = "nameCn", required = false) String nameCn,
                              @RequestParam(value = "nameLatin", required = false) String nameLatin,
                              @RequestParam(value = "protectionLevel", required = false) String protectionLevel,
                              @RequestParam(value = "habitat", required = false) String habitat,
                              @RequestParam(value = "morphology", required = false) String morphology,
                              @RequestParam(value = "intro", required = false) String intro,
                              @RequestParam(value = "source", required = false) String source,
                              RedirectAttributes ra) {
        SysUser me = requirePerm(PERM_SPECIES);
        try {
            speciesAdminService.updateInfo(id, nameCn, nameLatin, protectionLevel,
                    habitat, morphology, intro, source, me.getId());
            ra.addFlashAttribute("okMsg", "物种资料已保存，前台图鉴立即生效");
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return "redirect:/admin/species/edit?id=" + id;
    }

    @GetMapping("/admin/taxon/manage")
    public String taxon(Model model) {
        return page(model, PERM_SPECIES, "taxon_manage", "分类目录",
                "维护界—门—纲—目—科—属—种的节点，支持调整父子与排序。");
    }

    @GetMapping("/admin/knowledge/manage")
    public String knowledge(Model model) {
        return page(model, PERM_SPECIES, "knowledge_manage", "知识关系",
                "维护物种与知识实体之间的关联：栖息地、食物、分布、行为、观察方法。");
    }

    @GetMapping("/admin/science/manage")
    public String science(Model model) {
        return page(model, PERM_CONTENT, "science_manage", "科普内容",
                "维护科普文章的标题、正文与分类，支持草稿与发布。");
    }

    @GetMapping("/admin/announcement/manage")
    public String announcement(Model model) {
        return page(model, PERM_CONTENT, "announcement_manage", "公告",
                "维护公告的标题、正文与有效期，支持发布与撤回。");
    }

    private SysUser requirePerm(String perm) {
        SysUser me = CurrentUser.get();
        if (me == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (!roleService.hasFunc(me.getId(), perm)) {
            throw new BizException(403, "没有权限维护该内容（缺少 " + perm + "）");
        }
        return me;
    }

    private String blank(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private String page(Model model, String perm, String active, String title, String desc) {
        SysUser me = requirePerm(perm);
        model.addAttribute("pageTitle", title);
        model.addAttribute("pageDesc", desc);
        model.addAttribute("pagePerm", perm);
        return "admin/" + active;
    }
}
