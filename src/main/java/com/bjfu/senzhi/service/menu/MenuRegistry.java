package com.bjfu.senzhi.service.menu;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * 统一菜单注册表：各业务模块的入口在这里登记，页面不再各自拼菜单。
 *
 * <p>规则：</p>
 * <ul>
 *   <li>菜单可达性 = 登录 + 所需权限码；两者都满足才 allowed=true</li>
 *   <li>菜单只影响显示，<b>不替代接口鉴权</b></li>
 *   <li>新增模块入口请改本类，不要在 JSP 里手写链接</li>
 * </ul>
 */
@Component
public class MenuRegistry {

    @Autowired
    private RoleService roleService;

    /** 一个菜单项的定义：key / 名称 / 路径 / 需要的能力（null 表示登录即可） */
    private static final class Def {
        final String key; final String label; final String path; final String perm; final String group;
        Def(String key, String label, String path, String perm) {
            this(key, label, path, perm, null);
        }
        Def(String key, String label, String path, String perm, String group) {
            this.key = key; this.label = label; this.path = path; this.perm = perm; this.group = group;
        }
    }

    /** 分组标题：按任务书 4(3) 的八类能力归位，避免 21 项平铺 */
    private static final String G_MINE = "我的";
    private static final String G_DISCOVER = "发现与识别";
    private static final String G_COMMUNITY = "自然社区";
    private static final String G_EXPERT = "专家协作";
    private static final String G_SURVEY = "调查作业";
    private static final String G_SYS = "系统维护";

    private static final List<Def> DEFS;
    static {
        List<Def> list = new ArrayList<Def>();
        list.add(new Def("overview","系统概览",   "/admin/overview",         "SUPER_ADMIN", null));
        list.add(new Def("notice",  "站内通知",   "/notice/list",            null, G_MINE));
        list.add(new Def("profile", "个人中心",   "/profile",                null, G_MINE));
        list.add(new Def("qa",      "智能问答",   "/qa/session/list",        null, G_DISCOVER));
        list.add(new Def("expertQ", "专家问题",   "/expert/question/list",   null, G_EXPERT));
        list.add(new Def("identify","识图",       "/identify/file/list",     null, G_DISCOVER));
        list.add(new Def("audio",   "知音 · 声音辨识", "/audio/task/new",       "IDENTIFY", G_DISCOVER));
        list.add(new Def("community","社区交流",  "/community/post/list",    null, G_COMMUNITY));
        list.add(new Def("attr",    "专家认证",   "/expert/cert/mine",       null, G_EXPERT));
        list.add(new Def("area",    "作业区",     "/area/list",              "AREA", G_SURVEY));
        // 成员7：样点（作业区的组成部分，共用 AREA 权限码，不另造新码）
        list.add(new Def("site",    "样点",       "/admin/site/list",        "AREA", G_SURVEY));
        // 成员7：单位与成员管理（ORG_MEMBER 取自初始化数据里 ORG_MANAGER 角色的授权列表）
        list.add(new Def("org",     "单位管理",   "/admin/org/list",         "ORG_MEMBER", G_SURVEY));
        // 成员7：调查项目（承担单位 + 负责人 + 作业区绑定），权限码沿用 ORG_MANAGER 授权里的 PROJECT
        list.add(new Def("log",     "操作日志",   "/admin/log",              "LOG", G_SYS));
        list.add(new Def("config",  "接口配置",   "/admin/config",           "CONFIG", G_SYS));
        list.add(new Def("project", "项目管理",   "/admin/project/list",     "PROJECT", G_SURVEY));
        list.add(new Def("field",   "野外任务",   "/field/task",             "TASK_EXEC", G_SURVEY));
        list.add(new Def("certAudit","认证审核",  "/expert/cert/review",     "ROLE_GRANT", G_EXPERT));
        list.add(new Def("postAudit","内容审核与举报", "/admin/community/post/list", "CONTENT_AUDIT", G_COMMUNITY));
        list.add(new Def("users",   "账号管理",   "/admin/user/list",        "USER_ADMIN", G_SYS));
        // 成员4：我的收藏（登录即可，无权限码；图鉴收藏的入口）
        list.add(new Def("favorites", "我的收藏", "/my/favorites",           null, G_MINE));
        DEFS = Collections.unmodifiableList(list);
    }

    /** 侧边栏分组显示顺序（"我的"放最后） */
    public static java.util.List<String> groupOrder() {
        return java.util.Arrays.asList(G_MINE, G_DISCOVER, G_COMMUNITY, G_EXPERT, G_SURVEY, G_SYS);
    }

    /** 当前用户可见的菜单（含未通过的项，供页面判断） */
    public List<MenuItem> menusFor(SysUser loginUser) {
        if (loginUser == null) {
            return Collections.emptyList();
        }
        Set<String> owned = roleService.allFuncs(loginUser.getId());
        boolean all = owned.contains("*");
        List<MenuItem> result = new ArrayList<MenuItem>(DEFS.size());
        for (Def def : DEFS) {
            boolean allowed = (def.perm == null) || all || owned.contains(def.perm);
            // 「专家认证」是本人申请入口：管理员与超管走「认证审核」，不显示这条
            if (allowed && "attr".equals(def.key) && (all || owned.contains("ROLE_GRANT"))) {
                allowed = false;
            }
            result.add(new MenuItem(def.key, def.label, def.path, allowed, def.group));
        }
        return result;
    }
}
