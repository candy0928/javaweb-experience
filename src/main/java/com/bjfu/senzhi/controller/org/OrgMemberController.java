package com.bjfu.senzhi.controller.org;

import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SysOrg;
import com.bjfu.senzhi.entity.SysOrgMember;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.DataScopeService;
import com.bjfu.senzhi.service.org.OrgMemberService;
import com.bjfu.senzhi.service.org.OrgService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.impl.org.OrgMemberServiceImpl;
import com.bjfu.senzhi.util.BatchDeleteRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 单位成员管理 Controller —— 成员7。
 *
 * <p>路径遵循 2026-12-04 全组前缀规范：</p>
 * <ul>
 *   <li>页面：{@code GET /admin/org/member/list?orgId=}</li>
 *   <li>JSON：{@code GET /api/org/member/list}、{@code /api/org/member/candidates}、
 *       {@code POST /api/org/member/save|duty|remove}</li>
 * </ul>
 *
 * <p>成员页从「单位管理」列表点「成员」进入，所以父级单位是必填参数；
 * 单位不存在直接 404，而不是渲染一个空表。</p>
 *
 * <p><b>数据范围</b>：每个入口在 {@code requireFunc} 之后都必须再过
 * {@link DataScopeService#requireSameOrg}——单位管理者只能管本单位成员，
 * 系统管理员与超管不受限。只做功能位判定的话，手输 {@code ?orgId=其他单位}
 * 就能给别的单位加人（2026-12-04 复核时发现的越权，已补）。</p>
 */
@Controller
public class OrgMemberController {

    private static final Logger log = LoggerFactory.getLogger(OrgMemberController.class);

    private static final String PERM_ORG = "ORG_MEMBER";

    @Autowired
    private OrgMemberService memberService;

    @Autowired
    private OrgService orgService;

    @Autowired
    private RoleService roleService;

    @Autowired
    private DataScopeService dataScopeService;

    /* ==================== 页面 ==================== */

    @RequestMapping(value = "/admin/org/member/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "orgId", required = false) Long orgId,
                       Model model, HttpServletRequest request) {
        requireFunc(request, PERM_ORG);
        // 菜单入口不带参数：默认落到本人归属单位，避免 detail(null)
        if (orgId == null) {
            orgId = dataScopeService.orgIdOf(com.bjfu.senzhi.util.CurrentUser.id());
            if (orgId == null) {
                return "redirect:/admin/org/list";
            }
        }
        requireOrgInScope(request, orgId);
        SysOrg org = orgService.detail(orgId);
        model.addAttribute("org", org);
        model.addAttribute("members", memberService.members(orgId));
        model.addAttribute("dutyOptions", OrgMemberServiceImpl.dutyOptions());
        model.addAttribute("canManage", true);
        return "org/member";
    }

    /* ==================== JSON 接口 ==================== */

    @RequestMapping(value = "/api/org/member/list", method = RequestMethod.GET)
    @ResponseBody
    public Result<List<SysOrgMember>> listData(@RequestParam(value = "orgId", required = false) Long orgId,
                                               HttpServletRequest request) {
        try {
            requireFunc(request, PERM_ORG);
            requireOrgInScope(request, orgId);
            return Result.ok(memberService.members(orgId));
        } catch (BizException e) {
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("查询成员列表失败（系统）", e);
            return Result.fail(500, "查询失败：系统异常，请查看控制台日志");
        }
    }

    /** 候选人（弹窗里选人用），关键字可空 */
    @RequestMapping(value = "/api/org/member/candidates", method = RequestMethod.GET)
    @ResponseBody
    public Result<List<SysOrgMember>> candidates(@RequestParam(value = "orgId", required = false) Long orgId,
                                                 @RequestParam(value = "keyword", required = false) String keyword,
                                                 HttpServletRequest request) {
        try {
            requireFunc(request, PERM_ORG);
            requireOrgInScope(request, orgId);
            return Result.ok(memberService.candidates(orgId, keyword));
        } catch (BizException e) {
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("查询候选人失败（系统）", e);
            return Result.fail(500, "查询失败：系统异常，请查看控制台日志");
        }
    }

    /** 加入单位 */
    @RequestMapping(value = "/api/org/member/save", method = RequestMethod.POST)
    @ResponseBody
    public Result<SysOrgMember> save(@RequestParam(value = "orgId", required = false) Long orgId,
                                     @RequestParam(value = "userId", required = false) Long userId,
                                     @RequestParam(value = "duty", required = false) String duty,
                                     HttpServletRequest request) {
        try {
            requireFunc(request, PERM_ORG);
            requireOrgInScope(request, orgId);
            return Result.ok(memberService.add(orgId, userId, duty, currentUserId(request)));
        } catch (BizException e) {
            log.info("加入单位失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("加入单位失败（系统）", e);
            return Result.fail(500, "保存失败：系统异常，请查看控制台日志");
        }
    }

    /** 改职务 */
    @RequestMapping(value = "/api/org/member/duty", method = RequestMethod.POST)
    @ResponseBody
    public Result<SysOrgMember> changeDuty(@RequestParam(value = "memberId", required = false) Long memberId,
                                           @RequestParam(value = "duty", required = false) String duty,
                                           HttpServletRequest request) {
        try {
            requireFunc(request, PERM_ORG);
            requireOrgInScope(request, memberService.detail(memberId).getOrgId());
            return Result.ok(memberService.updateDuty(memberId, duty, currentUserId(request)));
        } catch (BizException e) {
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("修改成员职务失败（系统）", e);
            return Result.fail(500, "保存失败：系统异常，请查看控制台日志");
        }
    }

    /** 移出单位（置 LEFT，可再次加入恢复） */
    @RequestMapping(value = "/api/org/member/remove", method = RequestMethod.POST)
    @ResponseBody
    public Result<SysOrgMember> remove(@RequestParam(value = "memberId", required = false) Long memberId,
                                       HttpServletRequest request) {
        try {
            requireFunc(request, PERM_ORG);
            requireOrgInScope(request, memberService.detail(memberId).getOrgId());
            return Result.ok(memberService.remove(memberId, currentUserId(request)));
        } catch (BizException e) {
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("移出成员失败（系统）", e);
            return Result.fail(500, "操作失败：系统异常，请查看控制台日志");
        }
    }

    /**
     * 批量移出成员：接口形状与 {@code /api/org/member/remove} 一致，但收 {@code ids[]}，
     * 返回全组统一的 {@link DeleteResult}（successCount + failList）。
     *
     * <p>逐条独立事务：某一条失败（例如是最后一位在岗单位管理者）不影响其他条，
     * 失败原因进 failList，前端公共 ListUI 直接展示。</p>
     */
    @RequestMapping(value = "/api/org/member/batchRemove", method = RequestMethod.POST)
    @ResponseBody
    public Result<DeleteResult> batchRemove(@RequestParam(value = "ids[]", required = false) List<Long> ids,
                                            HttpServletRequest request) {
        try {
            requireFunc(request, PERM_ORG);
        } catch (BizException e) {
            return Result.fail(e.getCode(), e.getMessage());
        }
        if (ids == null || ids.isEmpty()) {
            return Result.fail(422, "请先选择要移出的成员");
        }
        if (ids.size() > 100) {
            return Result.fail(422, "一次最多移出 100 位，请分批操作");
        }
        if (ids.contains(null)) {
            return Result.fail(422, "参数不合法：存在空 id");
        }

        final Long operatorId = currentUserId(request);
        DeleteResult result = BatchDeleteRunner.run(ids, new BatchDeleteRunner.Deleter() {
            @Override
            public String deleteOne(Long id) {
                try {
                    // 逐条判范围：一条越权不影响其他条
                    requireOrgInScope(request, memberService.detail(id).getOrgId());
                    memberService.remove(id, operatorId);
                    return null;
                } catch (BizException e) {
                    return e.getMessage();
                } catch (Exception e) {
                    log.error("移出成员失败 id=" + id, e);
                    return "系统异常，请刷新后核实";
                }
            }
        });
        return Result.ok(result);
    }

    /* ==================== 鉴权 ==================== */

    private void requireFunc(HttpServletRequest request, String permCode) {
        Long userId = currentUserId(request);
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (!roleService.hasFunc(userId, permCode)) {
            throw new BizException(403, "没有权限执行该操作（缺少 " + permCode + "）");
        }
    }

    /**
     * 成员管理的数据范围：只能操作本单位（系统管理员、超管由 DataScopeService 放行）。
     *
     * <p>这是"手输 URL 也拦得住"的那一层——页面上不显示别的单位，不等于接口能访问。</p>
     */
    private void requireOrgInScope(HttpServletRequest request, Long orgId) {
        dataScopeService.requireSameOrg(currentUserId(request), orgId);
    }

    private Long currentUserId(HttpServletRequest request) {
        Object u = request.getAttribute("loginUser");
        if (u instanceof SysUser) {
            return ((SysUser) u).getId();
        }
        javax.servlet.http.HttpSession session = request.getSession(false);
        Object fromSession = (session == null) ? null : session.getAttribute("loginUser");
        return (fromSession instanceof SysUser) ? ((SysUser) fromSession).getId() : null;
    }
}
