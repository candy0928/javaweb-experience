package com.bjfu.senzhi.controller.frontend;

import com.bjfu.senzhi.mapper.PublicQaMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Map;

/**
 * 已公开问答（任务书 5(4)）：展示专家已答复、且提问人同意公开的问题。
 *
 * <p>边界：只读、不含附件、不展示提问人账号，只显示提问人昵称与专家姓名。</p>
 */
@Controller
public class PublicQaController {

    @Autowired
    private PublicQaMapper publicQaMapper;

    @GetMapping("/qa/public")
    public String list(Model model) {
        List<Map<String, Object>> rows = publicQaMapper.selectPublic(50);
        model.addAttribute("publicTitle", "已公开问答");
        model.addAttribute("publicActive", "qa");
        model.addAttribute("questions", rows);
        return "frontend/qa_public_page";
    }

    @GetMapping("/qa/public/{id}")
    public String detail(@PathVariable("id") Long id, Model model) {
        Map<String, Object> row = publicQaMapper.selectPublicById(id);
        model.addAttribute("publicTitle", "问答详情");
        model.addAttribute("publicActive", "qa");
        model.addAttribute("question", row);
        return "frontend/qa_public_detail_page";
    }
}
