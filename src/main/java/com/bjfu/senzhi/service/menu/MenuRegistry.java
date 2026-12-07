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

    /** 注册用户工作台左栏保留的入口（其余从顶部导航进入） */
    private static final java.util.Set<String> PLAIN_USER_KEYS =
            new java.util.HashSet<String>(java.util.Arrays.asList(
                    "notice", "profile", "favorites", "myIdentify", "myObservations",
                    "myPosts", "myQuestions", "attr", "expertQ"));

    /** 分组标题：按任务书 4(3) 的八类能力归位，避免 21 项平铺 */
    private static final String G_MINE = "我的";
    private static final String G_DISCOVER = "发现与识别";
    private static final String G_COMMUNITY = "自然社区";
    private static final String G_EXPERT = "专家协作";
    private static final String G_SURVEY = "调查作业";
    private static final String G_KNOWLEDGE = "物种与知识";
    private static final String G_SYS = "系统维护";

    /** 系统管理员（ADMIN）专用分组：他只治理，不做普通用户的业务操作 */
    private static final String A_ACCOUNT = "账号与权限";
    private static final String A_CONTENT = "内容与审核";
    private static final String A_ORG = "单位维护";
    private static final String A_KNOWLEDGE = "基础资料";
    private static final String E_WORK = "专家工作";
    private static final String E_BUILD = "物种共建";
    private static final String O_ORG = "本单位";
    private static final String A_PERSONAL = "个人";

    private static final List<Def> DEFS;
    static {
        List<Def> list = new ArrayList<Def>();
        list.add(new Def("overview","系统概览",   "/admin/overview",         "SUPER_ADMIN", null));
        list.add(new Def("notice",  "站内通知",   "/notice/list",            null, G_MINE));
        list.add(new Def("profile", "个人中心",   "/profile",                null, G_MINE));
        list.add(new Def("expertQ", "专家问题",   "/expert/question/list",   null, G_MINE));
        list.add(new Def("attr",    "专家认证",   "/expert/cert/mine",       null, G_MINE));
        list.add(new Def("area",    "作业区",     "/area/list",              "AREA", G_SURVEY));
        // 成员7：样点（作业区的组成部分，共用 AREA 权限码，不另造新码）
        list.add(new Def("site",    "样点",       "/admin/site/list",        "AREA", G_SURVEY));
        // 成员7：单位与成员管理（ORG_MEMBER 取自初始化数据里 ORG_MANAGER 角色的授权列表）
        list.add(new Def("org",     "单位管理",   "/admin/org/list",         "ORG_MEMBER", G_SURVEY));
        // 成员7：调查项目（承担单位 + 负责人 + 作业区绑定），权限码沿用 ORG_MANAGER 授权里的 PROJECT
        list.add(new Def("roleFunc", "身份与权限", "/admin/role/func/list",  "ROLE_GRANT", G_SYS));
        list.add(new Def("log",     "操作日志",   "/admin/log",              "LOG", G_SYS));
        list.add(new Def("config",  "接口配置",   "/admin/config",           "CONFIG", G_SYS));
        list.add(new Def("project", "项目管理",   "/admin/project/list",     "PROJECT", G_SURVEY));
        list.add(new Def("field",   "野外任务",   "/field/task",             "TASK_EXEC", G_SURVEY));
        list.add(new Def("certAudit","认证审核",  "/expert/cert/review",     "ROLE_GRANT", G_EXPERT));
        list.add(new Def("postAudit","内容审核与举报", "/admin/community/post/list", "CONTENT_AUDIT", G_KNOWLEDGE));
        list.add(new Def("users",   "账号管理",   "/admin/user/list",        "USER_ADMIN", G_SYS));
        // 任务书 8(1)：分类、物种资料、知识关系、科普内容、公告（框架已建，内容待接入）
        list.add(new Def("speciesMgr",  "物种资料", "/admin/species/manage",     "SPECIES_MANAGE",  G_KNOWLEDGE));
        list.add(new Def("speciesSuggestReview","物种建议审核","/admin/suggestion/list","SPECIES_MANAGE", G_KNOWLEDGE));
        list.add(new Def("taxonMgr",    "分类目录", "/admin/taxon/manage",       "SPECIES_MANAGE",  G_KNOWLEDGE));
        list.add(new Def("knowledgeMgr", "知识关系", "/admin/knowledge/manage",   "SPECIES_MANAGE",  G_KNOWLEDGE));
        list.add(new Def("scienceMgr",  "科普内容", "/admin/science/manage",     "CONTENT_PUBLISH", G_KNOWLEDGE));
        list.add(new Def("announceMgr", "公告",     "/admin/announcement/manage","CONTENT_PUBLISH", G_KNOWLEDGE));
        // 成员4：我的收藏（登录即可，无权限码；图鉴收藏的入口）
        list.add(new Def("favorites", "我的收藏", "/my/favorites",           null, G_MINE));
        // 2026-12-06 注册用户工作台收口：识图/知音等从顶部导航进入，左栏只放"我的"记录
        list.add(new Def("myIdentify",  "我的识别",    "/identify/task/list",   null, G_MINE));
        list.add(new Def("myQuestions", "我的提问",    "/qa/session/list",      null, G_MINE));
        list.add(new Def("myPosts",     "我的社区分享", "/community/post/mine",  null, G_MINE));
        // 以下入口已确认位置，页面待实现：统一指向占位页，避免 404
        list.add(new Def("speciesSuggest","物种知识建议","/expert/suggestion",     "SPECIES_SUGGEST", E_BUILD));
        list.add(new Def("myObservations","我的观察",    "/field/observations",   null,             G_MINE));
        list.add(new Def("taskManage",    "任务分派",   "/field/tasks",          "TASK_MANAGE",    G_SURVEY));
        list.add(new Def("exportStats",   "成果统计与导出","/field/tasks",        "EXPORT",         G_SURVEY));
        list.add(new Def("members",       "成员管理",   "/admin/org/member/list",  "ORG_MEMBER",     O_ORG));
        DEFS = Collections.unmodifiableList(list);
    }

    /** 侧边栏分组显示顺序（"我的"放最后） */
    public static java.util.List<String> groupOrder() {
        return java.util.Arrays.asList(G_MINE, E_BUILD, G_SURVEY, G_KNOWLEDGE, G_SYS, G_EXPERT);
    }

    /** 按角色给出分组顺序：系统管理员用另一套分组名 */
    public java.util.List<String> groupOrderFor(SysUser loginUser) {
        if (loginUser == null) {
            return groupOrder();
        }
        java.util.Set<String> owned = roleService.allFuncs(loginUser.getId());
        boolean superAdmin = owned.contains("*") || owned.contains("SUPER_ADMIN");
        if (!superAdmin && owned.contains("USER_ADMIN")) {
            // 双身份（如"用户+管理员"）：管理分组之外也显示「我的」业务记录
            boolean adminWithBusiness = owned.contains("IDENTIFY") || owned.contains("POST") || owned.contains("ASK");
            if (adminWithBusiness) {
                return java.util.Arrays.asList(A_ACCOUNT, A_CONTENT, A_KNOWLEDGE, A_ORG, G_SYS, A_PERSONAL, G_MINE);
            }
            return java.util.Arrays.asList(A_ACCOUNT, A_CONTENT, A_KNOWLEDGE, A_ORG, G_SYS, A_PERSONAL);
        }
        boolean expert = owned.contains("VERIFY") || owned.contains("EXPERT_REPLY");
        if (expert) {
            return java.util.Arrays.asList(G_MINE, E_BUILD);
        }
        boolean orgManager = !expert && owned.contains("TASK_MANAGE");
        if (orgManager) {
            return java.util.Arrays.asList(G_MINE, O_ORG, G_SURVEY);
        }
        return groupOrder();
    }

    /** 当前用户可见的菜单（含未通过的项，供页面判断） */
    public List<MenuItem> menusFor(SysUser loginUser) {
        if (loginUser == null) {
            return Collections.emptyList();
        }
        Set<String> owned = roleService.allFuncs(loginUser.getId());
        boolean all = owned.contains("*");
        boolean superAdmin = all || owned.contains("SUPER_ADMIN");
        // 系统管理员（有 USER_ADMIN 但不是超管）：只看治理类入口
        boolean adminOnly = !superAdmin && owned.contains("USER_ADMIN");
        boolean expert = !superAdmin && !adminOnly
                && (owned.contains("VERIFY") || owned.contains("EXPERT_REPLY"));
        boolean orgManager = !superAdmin && !adminOnly && !expert && owned.contains("TASK_MANAGE");
        boolean fieldWorker = !superAdmin && !adminOnly && !expert && !orgManager
                && owned.contains("TASK_EXEC");
        // 角色码判断：这些入口属于"某一类人自己的工作台"，超管即使有 * 也不该出现
        Long uid = loginUser.getId();
        boolean isExpertRole = roleService.hasRole(uid, "EXPERT");
        boolean isWorkerRole = roleService.hasRole(uid, "FIELD_WORKER");
        boolean isOrgManagerRole = roleService.hasRole(uid, "ORG_MANAGER");
        List<MenuItem> result = new ArrayList<MenuItem>(DEFS.size());
        for (Def def : DEFS) {
            boolean allowed = (def.perm == null) || all || owned.contains(def.perm);
            // 「专家认证」是本人申请入口：管理员与超管走「认证审核」，不显示这条
            if (allowed && "attr".equals(def.key) && (all || owned.contains("ROLE_GRANT"))) {
                allowed = false;
            }
            boolean adminWithBusiness = adminOnly
                    && (owned.contains("IDENTIFY") || owned.contains("POST") || owned.contains("ASK"));
            if (allowed && adminOnly && isBusinessEntry(def.key)) {
                // 纯导航类业务入口由顶部导航承担；「我的」记录类入口对双身份账号保留
                boolean myRecord = "myIdentify".equals(def.key) || "myQuestions".equals(def.key)
                        || "myPosts".equals(def.key) || "myObservations".equals(def.key);
                allowed = adminWithBusiness && myRecord;
            }
            // 作业人员的「我的观察」与「野外任务」指向同一处，合并只保留「野外任务」
            if (allowed && fieldWorker && "myObservations".equals(def.key)) {
                allowed = false;
            }
            // 「专家认证」只给还没当专家的普通用户：专家/作业人员/管理员都不需要申请
            if (allowed && "attr".equals(def.key)
                    && (all || expert || orgManager || fieldWorker || owned.contains("ROLE_GRANT"))) {
                allowed = false;
            }
            if (allowed && orgManager && isNonBusinessForOrgMgr(def.key)) {
                allowed = false;      // 单位管理者只看本单位业务，不逛识图/收藏
            }
            if (allowed && !roleScopeMatches(def.key, isExpertRole, isWorkerRole, isOrgManagerRole)) {
                allowed = false;      // 角色专属工作台入口，别的角色（含超管）不显示
            }
            // 注册用户（无特殊角色）：工作台左栏只放"我的"记录，识图/知音等走顶部导航
            boolean plainUser = !all && !adminOnly && !expert && !orgManager && !fieldWorker;
            if (allowed && plainUser && !PLAIN_USER_KEYS.contains(def.key)) {
                allowed = false;
            }
            String group = adminOnly
                    ? (adminWithBusiness && def.group != null && def.group.equals(G_MINE) ? G_MINE : adminGroupOf(def))
                    : expert ? expertGroupOf(def)
                    : orgManager ? orgManagerGroupOf(def)
                    : plainUser ? G_MINE
                    : def.group;
            result.add(new MenuItem(def.key, def.label, def.path, allowed, group));
        }
        return result;
    }

    /**
     * 角色专属入口：只出现在对应角色的工作台里。
     *
     * <p>这类入口是"我的待办/我的记录"，不属于通用能力，所以超管的 {@code *} 也不应展开它们。</p>
     */
    private static boolean roleScopeMatches(String key, boolean isExpert, boolean isWorker, boolean isOrgManager) {
        if ("speciesSuggest".equals(key)) {
            return isExpert;
        }
        // 我的观察是"本人的记录"，任何登录用户都能看自己的（服务层按数据范围过滤）
        if ("myObservations".equals(key)) {
            return true;
        }
        if ("taskManage".equals(key) || "exportStats".equals(key) || "members".equals(key)) {
            return isOrgManager;
        }
        return true;
    }

    /** 面向普通用户的业务入口（系统管理员不做这些；超管保留，任务书要求他可进所有模块） */
    private static boolean isBusinessEntry(String key) {
        return "identify".equals(key) || "audio".equals(key) || "qa".equals(key)
                || "community".equals(key) || "favorites".equals(key)
                || "myIdentify".equals(key) || "myQuestions".equals(key)
                || "myPosts".equals(key) || "myObservations".equals(key);
    }

    /** 单位管理者不需要的普通用户入口 */
    private static boolean isNonBusinessForOrgMgr(String key) {
        return "favorites".equals(key) || "identify".equals(key)
                || "audio".equals(key) || "qa".equals(key);
    }

    /** 专家的归组：专家工作 / 物种共建 / 自然社区 / 发现与识别 / 我的 */
    private static String expertGroupOf(Def def) {
        if ("speciesSuggest".equals(def.key)) return E_BUILD;
        return def.group;
    }

    /** 单位管理者的归组：本单位 / 调查作业 / 自然社区 / 我的 */
    private static String orgManagerGroupOf(Def def) {
        if ("org".equals(def.key) || "members".equals(def.key)) return O_ORG;
        return def.group;
    }

    /** 系统管理员的归组：账号与权限 / 内容与审核 / 单位维护 / 系统维护 / 个人 */
    private static String adminGroupOf(Def def) {
        if ("users".equals(def.key)) return A_ACCOUNT;
        if (def.group != null && def.group.equals(G_KNOWLEDGE)) return A_KNOWLEDGE;
        if ("postAudit".equals(def.key) || "expertQ".equals(def.key) || "certAudit".equals(def.key)) return A_CONTENT;
        if ("org".equals(def.key)) return A_ORG;
        if ("log".equals(def.key) || "config".equals(def.key)) return G_SYS;
        if ("notice".equals(def.key) || "profile".equals(def.key)) return A_PERSONAL;
        return def.group;
    }
}
