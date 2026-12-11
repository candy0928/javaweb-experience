package com.bjfu.senzhi.controller.frontend;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.util.CurrentUser;
import com.bjfu.senzhi.mapper.PublicQaMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 游客预览页（未登录也能看模块长什么样）。
 *
 * <p>设计意图：登录后才能用的模块，游客点进去不再直接跳登录页，而是先看到
 * 「这个模块做什么、有哪些功能」的示意页；页面上任何操作按钮都引导登录。</p>
 *
 * <p>安全边界：本页只渲染固定的示意内容，不查询任何业务数据，
 * 因此不会把某个用户的识别记录、任务或观察暴露给游客。</p>
 */
@Controller
public class PreviewController {

    @Autowired
    private PublicQaMapper publicQaMapper;

    /** 模块 key → 页面文案；key 与公开导航的 menu.key 保持一致 */
    private static final Map<String, String[]> MODULES;
    static {
        Map<String, String[]> m = new LinkedHashMap<String, String[]>();
        m.put("identify", new String[]{"识图", "上传一张照片，先得到候选物种，再进入完整档案。",
                "图片上传 · 识别任务 · 候选与置信度 · 历史记录", "/identify/file/list"});
        m.put("audio", new String[]{"知音", "把听见的声音留下来，交给模型判断它属于谁。",
                "音频上传 · 试听 · 声音辨识 · 转观察记录", "/audio/task/new"});
        m.put("qa", new String[]{"知道", "带着问题出发，得到有来源的回答。",
                "自然语言提问 · 知识库引用 · 历史会话 · 转专家", "/qa/session/list"});
        m.put("expertQ", new String[]{"专家问答", "拿不准的物种和特征，交给专家看一眼。",
                "提交问题 · 管理员分派 · 专家答复 · 补充材料", "/expert/question/list"});
        m.put("field", new String[]{"野外作业", "携一册素笺入林，所见所闻，皆录作凭据。",
                "任务接收 · 计划点位 · GPS 定位 · 观察采集 · 提交验收", "/field/tasks"});
        MODULES = java.util.Collections.unmodifiableMap(m);
    }

    @GetMapping("/preview/{module}")
    public String preview(@PathVariable("module") String module, Model model) {
        // 专家问答统一走公开问答 hub，不再保留单独的预览布局
        if ("expertQ".equals(module)) {
            return "redirect:/expert/question/hub";
        }
        // 已登录用户直接去真实页面，预览页只服务游客
        SysUser me = CurrentUser.get();
        if (me != null && MODULES.containsKey(module)) {
            return "redirect:" + MODULES.get(module)[3];
        }
        String[] meta = MODULES.get(module);
        if (meta == null) {
            return "redirect:/";
        }
        model.addAttribute("publicTitle", meta[0] + " · 登录后使用");
        model.addAttribute("publicActive", module);
        model.addAttribute("previewModule", module);
        model.addAttribute("previewTitle", meta[0]);
        model.addAttribute("previewLead", meta[1]);
        model.addAttribute("previewPoints", meta[2].split(" · "));
        model.addAttribute("previewTarget", meta[3]);
        // 专家问答预览页同时展示「已公开问答」（任务书 5(4)）
        if ("expertQ".equals(module)) {
            model.addAttribute("publicQuestions", publicQaMapper.selectPublic(3));
        }
        return "frontend/preview";
    }
}
