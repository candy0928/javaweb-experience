package com.bjfu.senzhi.controller.frontend;

import com.bjfu.senzhi.controller.species.SpeciesController;
import com.bjfu.senzhi.controller.community.PostController;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import javax.servlet.http.HttpServletRequest;
import com.bjfu.senzhi.util.CurrentUser;

/** 公共导航只提供固定路径；业务读写权限仍由各模块校验。 */
@ControllerAdvice
public class PublicNavigationAdvice {
    /** 只有识图与知音：从顶部导航进入时用公共浏览壳（无工作台侧栏），与知识/社区一致 */
    private static final String PUBLIC_SHELL = "?shell=public";

    public static List<Map<String, String>> items() {
        return Arrays.asList(menu("home","首页","/"),
            menu("identify","识图","/identify/task/new"+PUBLIC_SHELL),
            menu("audio","知音","/audio/task/new"+PUBLIC_SHELL),
            menu("atlas","知识","/species/list"),
            menu("qa","知道","/qa/session/list"),
            menu("community","自然社区","/community/posts"),
            menu("expertQ","专家问答","/expert/question/list"),
            menu("field","野外作业","/field/task"));
    }
    @ModelAttribute
    public void expose(HttpServletRequest request) {
        request.setAttribute("publicMenus", items()); request.setAttribute("publicHomePath", "/");
        if (CurrentUser.get() != null) request.setAttribute("loginUser", CurrentUser.get());
    }
    private static Map<String,String> menu(String key,String label,String path) {
        Map<String,String> item = new LinkedHashMap<String,String>();item.put("key",key);item.put("label",label);item.put("path",path);return item;
    }
}
