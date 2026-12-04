package com.bjfu.senzhi.controller.admin;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 待建页面占位（阶段交付用）。
 *
 * <p>菜单里已经确认位置、但页面尚未实现的入口统一指向这里，避免点了 404。
 * 每个入口一个固定路径，等页面做好后把菜单路径改过去即可，不用改菜单结构。</p>
 */
@Controller
public class TodoPlaceholderController {

    @Autowired
    private RoleService roleService;

    /** 每个占位入口对应的功能位：和菜单一致，避免手输 URL 绕过 */
    private static final Map<String, String> PERMS;
    static {
        Map<String, String> map = new LinkedHashMap<String, String>();
        map.put("verify", "VERIFY");
        map.put("species-suggest", "SPECIES_SUGGEST");
        map.put("observations", "OBSERVE_FIELD");
        map.put("task-manage", "TASK_MANAGE");
        map.put("export", "EXPORT");
        map.put("members", "ORG_MEMBER");
        PERMS = java.util.Collections.unmodifiableMap(map);
    }

    private static final Map<String, String> TITLES;
    static {
        Map<String, String> map = new LinkedHashMap<String, String>();
        map.put("verify",          "待我鉴定");
        map.put("species-suggest", "物种知识建议");
        map.put("observations",    "我的观察记录");
        map.put("task-manage",     "任务分派");
        map.put("export",          "成果统计与导出");
        map.put("members",         "成员管理");
        TITLES = java.util.Collections.unmodifiableMap(map);
    }

    @GetMapping("/todo/{key}")
    public String show(@PathVariable("key") String key, Model model) {
        SysUser me = CurrentUser.get();
        if (me == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        String perm = PERMS.get(key);
        if (perm != null && !roleService.hasFunc(me.getId(), perm)) {
            throw new BizException(403, "没有访问该入口的权限（缺少 " + perm + "）");
        }
        String title = TITLES.get(key);
        if (title == null) {
            title = "待建页面";
        }
        model.addAttribute("todoTitle", title);
        model.addAttribute("todoKey", key);
        model.addAttribute("todoNote", "该入口已在菜单中确认，页面功能正在实现，稍后接入。");
        return "common/todo_placeholder";
    }
}
