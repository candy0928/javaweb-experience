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
        final String key; final String label; final String path; final String perm;
        Def(String key, String label, String path, String perm) {
            this.key = key; this.label = label; this.path = path; this.perm = perm;
        }
    }

    private static final List<Def> DEFS;
    static {
        List<Def> list = new ArrayList<Def>();
        list.add(new Def("overview","系统概览",   "/admin/overview",         "SUPER_ADMIN"));
        list.add(new Def("notice",  "站内通知",   "/notice/list",            null));
        list.add(new Def("profile", "个人中心",   "/profile",                null));
        list.add(new Def("qa",      "智能问答",   "/qa/session/list",        null));
        list.add(new Def("expertQ", "专家问题",   "/expert/question/list",   null));
        list.add(new Def("identify","识图",       "/identify/file/list",     null));
        list.add(new Def("audio",   "知音 · 声音辨识", "/audio/task/new",       "IDENTIFY"));
        list.add(new Def("community","社区交流",  "/community/post/list",    null));
        list.add(new Def("attr",    "专家认证",   "/expert/cert/mine",       null));
        list.add(new Def("area",    "作业区",     "/area/list",              "AREA"));
        // 成员7：样点（作业区的组成部分，共用 AREA 权限码，不另造新码）
        list.add(new Def("site",    "样点",       "/admin/site/list",        "AREA"));
        // 成员7：单位与成员管理（ORG_MEMBER 取自初始化数据里 ORG_MANAGER 角色的授权列表）
        list.add(new Def("org",     "单位管理",   "/admin/org/list",         "ORG_MEMBER"));
        // 成员7：调查项目（承担单位 + 负责人 + 作业区绑定），权限码沿用 ORG_MANAGER 授权里的 PROJECT
        list.add(new Def("log",     "操作日志",   "/admin/log",              "LOG"));
        list.add(new Def("config",  "接口配置",   "/admin/config",           "CONFIG"));
        list.add(new Def("project", "项目管理",   "/admin/project/list",     "PROJECT"));
        list.add(new Def("field",   "野外任务",   "/field/task",             "TASK_EXEC"));
        list.add(new Def("certAudit","认证审核",  "/expert/cert/review",     "ROLE_GRANT"));
        list.add(new Def("postAudit","内容审核",  "/admin/community/post/list", "CONTENT_AUDIT"));
        list.add(new Def("reports",  "举报处理",  "/admin/community/report/list", "CONTENT_AUDIT"));
        list.add(new Def("users",   "账号管理",   "/admin/user/list",        "USER_ADMIN"));
        // 成员4：我的收藏（登录即可，无权限码；图鉴收藏的入口）
        list.add(new Def("favorites", "我的收藏", "/my/favorites",           null));
        DEFS = Collections.unmodifiableList(list);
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
            result.add(new MenuItem(def.key, def.label, def.path, allowed));
        }
        return result;
    }
}
