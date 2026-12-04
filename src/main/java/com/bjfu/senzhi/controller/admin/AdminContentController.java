package com.bjfu.senzhi.controller.admin;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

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

    @GetMapping("/admin/species/manage")
    public String species(Model model) {
        return page(model, PERM_SPECIES, "species_manage", "物种资料",
                "维护物种的中文名、学名、保护级别、生境与形态、分类归属。");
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

    private String page(Model model, String perm, String active, String title, String desc) {
        SysUser me = CurrentUser.get();
        if (me == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (!roleService.hasFunc(me.getId(), perm)) {
            throw new BizException(403, "没有权限维护该内容（缺少 " + perm + "）");
        }
        model.addAttribute("pageTitle", title);
        model.addAttribute("pageDesc", desc);
        model.addAttribute("pagePerm", perm);
        return "admin/" + active;
    }
}
