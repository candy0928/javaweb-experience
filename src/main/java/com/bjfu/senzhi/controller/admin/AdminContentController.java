package com.bjfu.senzhi.controller.admin;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import com.bjfu.senzhi.entity.Species;
import com.bjfu.senzhi.service.admin.AnnouncementService;
import com.bjfu.senzhi.service.admin.KnowledgeAdminService;
import com.bjfu.senzhi.service.admin.SpeciesAdminService;
import com.bjfu.senzhi.entity.Post;
import com.bjfu.senzhi.mapper.PostMapper;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

    @Autowired
    private KnowledgeAdminService knowledgeAdminService;

    @Autowired
    private AnnouncementService announcementService;

    @Autowired
    private PostMapper postMapper;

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
        //给视图传数据专用；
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


    @GetMapping("/admin/knowledge/manage")
    public String knowledge(@RequestParam(value = "speciesId", required = false) Long speciesId,
                            @RequestParam(value = "relationType", required = false) String relationType,
                            @RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                            Model model) {
        requirePerm(PERM_SPECIES);
        String type = blank(relationType);
        int page = pageNum < 1 ? 1 : pageNum;
        long total = knowledgeAdminService.count(speciesId, type);
        model.addAttribute("pageTitle", "知识关系");
        model.addAttribute("pageDesc", "维护物种与知识实体之间的关联：栖息于、取食、分布于、行为、观察方法。保存后物种详情页立即生效。");
        model.addAttribute("pagePerm", PERM_SPECIES);
        model.addAttribute("rows", knowledgeAdminService.relations(speciesId, type, page, 20));
        model.addAttribute("total", total);
        model.addAttribute("pageNum", page);
        model.addAttribute("pageSize", 20);
        model.addAttribute("speciesId", speciesId);
        model.addAttribute("relationType", type);
        model.addAttribute("relationTypes", StatusDict.options(StatusDict.KNOWLEDGE_RELATION));
        model.addAttribute("speciesOptions", knowledgeAdminService.speciesOptions());
        model.addAttribute("entities", knowledgeAdminService.entities(null));
        return "admin/knowledge_manage";
    }

    @PostMapping("/admin/knowledge/add")
    public String knowledgeAdd(@RequestParam("speciesId") Long speciesId,
                               @RequestParam("entityId") Long entityId,
                               @RequestParam("relationType") String relationType,
                               @RequestParam(value = "relationDesc", required = false) String relationDesc,
                               @RequestParam(value = "source", required = false) String source,
                               RedirectAttributes ra) {
        SysUser me = requirePerm(PERM_SPECIES);
        try {
            knowledgeAdminService.addRelation(speciesId, entityId, relationType, relationDesc, source, me.getId());
            ra.addFlashAttribute("okMsg", "关联已添加，物种详情页立即生效");
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return "redirect:/admin/knowledge/manage?speciesId=" + speciesId;
    }

    @PostMapping("/admin/knowledge/remove")
    public String knowledgeRemove(@RequestParam("id") Long id,
                                  @RequestParam(value = "speciesId", required = false) Long speciesId,
                                  RedirectAttributes ra) {
        SysUser me = requirePerm(PERM_SPECIES);
        try {
            knowledgeAdminService.removeRelation(id, me.getId());
            ra.addFlashAttribute("okMsg", "关联已删除");
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return speciesId == null
                ? "redirect:/admin/knowledge/manage"
                : "redirect:/admin/knowledge/manage?speciesId=" + speciesId;
    }

    @GetMapping("/admin/science/manage")
    public String science(@RequestParam(value = "status", required = false) String status,
                          @RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                          Model model) {
        requirePerm(PERM_CONTENT);
        String st = blank(status);
        int p = Math.max(1, pageNum);
        int size = 10;
        long total = postMapper.countAdminByCategory("SCIENCE", st);
        java.util.List<Post> rows = postMapper.selectAdminByCategory("SCIENCE", st, (long) (p - 1) * size, size);
        model.addAttribute("rows", rows);
        model.addAttribute("total", total);
        model.addAttribute("statusFilter", st);
        model.addAttribute("pageNum", p);
        model.addAttribute("pageSize", size);
        model.addAttribute("totalPages", total == 0 ? 1 : (int) Math.ceil(total / (double) size));
        return "admin/science_manage";
    }

    @GetMapping("/admin/science/edit")
    public String scienceEdit(@RequestParam(value = "id", required = false) Long id, Model model) {
        requirePerm(PERM_CONTENT);
        if (id != null) {
            Post post = postMapper.selectByIdAny(id);
            if (post == null || !"SCIENCE".equals(post.getCategory())) {
                throw new BizException(404, "科普内容不存在");
            }
            model.addAttribute("post", post);
        }
        return "admin/science_edit";
    }

    @PostMapping("/admin/science/save")
    public String scienceSave(@RequestParam(value = "id", required = false) Long id,
                              @RequestParam("title") String title,
                              @RequestParam("content") String content,
                              @RequestParam(value = "publish", required = false) String publish,
                              RedirectAttributes ra) {
        SysUser me = requirePerm(PERM_CONTENT);
        String t = blank(title);
        String c = blank(content);
        if (t == null || c == null) {
            ra.addFlashAttribute("errMsg", "标题和正文不能为空");
            return "redirect:/admin/science/edit" + (id == null ? "" : "?id=" + id);
        }
        boolean toPublish = "1".equals(publish);
        if (id == null) {
            Post post = new Post();
            post.setAuthorId(me.getId());
            post.setCategory("SCIENCE");
            post.setTitle(t);
            post.setContent(c);
            post.setStatus(toPublish ? "PUBLISHED" : "DRAFT");
            post.setCreateBy(me.getId());
            postMapper.insertDraft(post);
            if (toPublish) {
                postMapper.setScienceStatus(post.getId(), "PUBLISHED");
            }
            ra.addFlashAttribute("okMsg", toPublish ? "科普内容已发布" : "科普内容已保存为待发布");
        } else {
            Post existing = postMapper.selectByIdAny(id);
            if (existing == null || !"SCIENCE".equals(existing.getCategory())) {
                ra.addFlashAttribute("errMsg", "科普内容不存在");
                return "redirect:/admin/science/manage";
            }
            postMapper.updateAdminScience(id, t, c, me.getId());
            if (toPublish && !"PUBLISHED".equals(existing.getStatus())) {
                postMapper.setScienceStatus(id, "PUBLISHED");
            }
            ra.addFlashAttribute("okMsg", toPublish ? "已保存并发布" : "已保存");
        }
        return "redirect:/admin/science/manage";
    }

    @PostMapping("/admin/science/{id}/status")
    public String scienceStatus(@PathVariable("id") Long id,
                                @RequestParam("to") String to,
                                RedirectAttributes ra) {
        requirePerm(PERM_CONTENT);
        Post post = postMapper.selectByIdAny(id);
        if (post == null || !"SCIENCE".equals(post.getCategory())) {
            ra.addFlashAttribute("errMsg", "科普内容不存在");
            return "redirect:/admin/science/manage";
        }
        String target = "PUBLISHED".equals(to) ? "PUBLISHED" : "OFFLINE";
        postMapper.setScienceStatus(id, target);
        ra.addFlashAttribute("okMsg", "已" + ("PUBLISHED".equals(target) ? "发布" : "下架") + "：" + post.getTitle());
        return "redirect:/admin/science/manage";
    }

    /** 公告批量删除（逻辑删除），供 list-ui.js 调用 */
    @PostMapping("/admin/announcement/batchDelete")
    @org.springframework.web.bind.annotation.ResponseBody
    public com.bjfu.senzhi.dto.Result<DeleteResult> batchDeleteAnnouncements(
            @RequestParam(value = "ids[]", required = false) java.util.List<Long> ids) {
        SysUser me = requirePerm(PERM_CONTENT);
        if (ids == null || ids.isEmpty()) throw new BizException(422, "请选择要删除的公告");
        if (ids.size() > 200) throw new BizException(422, "一次最多删除 200 条");
        DeleteResult result = DeleteResult.empty();
        for (Long id : ids) {
            try {
                announcementService.remove(id, me.getId());
                result.ok();
            } catch (BizException e) {
                result.fail(id, e.getMessage());
            }
        }
        return com.bjfu.senzhi.dto.Result.ok(result);
    }

    /** 科普内容批量删除（逻辑删除 post，category=SCIENCE） */
    @PostMapping("/admin/science/batchDelete")
    @org.springframework.web.bind.annotation.ResponseBody
    public com.bjfu.senzhi.dto.Result<DeleteResult> batchDeleteScience(
            @RequestParam(value = "ids[]", required = false) java.util.List<Long> ids) {
        requirePerm(PERM_CONTENT);
        if (ids == null || ids.isEmpty()) throw new BizException(422, "请选择要删除的科普内容");
        if (ids.size() > 200) throw new BizException(422, "一次最多删除 200 条");
        DeleteResult result = DeleteResult.empty();
        for (Long id : ids) {
            try {
                com.bjfu.senzhi.entity.Post post = postMapper.selectByIdAny(id);
                if (post == null || !"SCIENCE".equals(post.getCategory())) {
                    result.fail(id, "科普内容不存在");
                } else if (postMapper.softDelete(id) != 1) {
                    result.fail(id, "删除失败，可能已被删除");
                } else {
                    result.ok();
                }
            } catch (RuntimeException e) {
                result.fail(id, "删除失败：" + e.getMessage());
            }
        }
        return com.bjfu.senzhi.dto.Result.ok(result);
    }

    @GetMapping("/admin/announcement/manage")
    public String announcement(@RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                               Model model) {
        requirePerm(PERM_CONTENT);
        int page = pageNum < 1 ? 1 : pageNum;
        model.addAttribute("pageTitle", "公告");
        model.addAttribute("pageDesc", "发布、撤回与删除全站公告；发布后前台「公告」页立即出现。");
        model.addAttribute("pagePerm", PERM_CONTENT);
        model.addAttribute("rows", announcementService.page(page, 20));
        model.addAttribute("total", announcementService.count());
        model.addAttribute("pageNum", page);
        model.addAttribute("pageSize", 20);
        return "admin/announcement_manage";
    }

    @PostMapping("/admin/announcement/save")
    public String announcementSave(@RequestParam(value = "id", required = false) Long id,
                                   @RequestParam(value = "title", required = false) String title,
                                   @RequestParam(value = "content", required = false) String content,
                                   @RequestParam(value = "status", required = false) String status,
                                   RedirectAttributes ra) {
        SysUser me = requirePerm(PERM_CONTENT);
        try {
            announcementService.save(id, title, content, status, me.getId());
            ra.addFlashAttribute("okMsg", "公告已保存");
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return "redirect:/admin/announcement/manage";
    }

    @PostMapping("/admin/announcement/status")
    public String announcementStatus(@RequestParam("id") Long id,
                                     @RequestParam("status") String status,
                                     RedirectAttributes ra) {
        SysUser me = requirePerm(PERM_CONTENT);
        try {
            announcementService.changeStatus(id, status, me.getId());
            ra.addFlashAttribute("okMsg", "PUBLISHED".equals(status) ? "公告已发布" : "公告已撤回");
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return "redirect:/admin/announcement/manage";
    }

    @PostMapping("/admin/announcement/remove")
    public String announcementRemove(@RequestParam("id") Long id, RedirectAttributes ra) {
        SysUser me = requirePerm(PERM_CONTENT);
        try {
            announcementService.remove(id, me.getId());
            ra.addFlashAttribute("okMsg", "公告已删除");
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return "redirect:/admin/announcement/manage";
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
