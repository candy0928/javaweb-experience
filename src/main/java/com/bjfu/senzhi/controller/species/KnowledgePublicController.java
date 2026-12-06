package com.bjfu.senzhi.controller.species;

import com.bjfu.senzhi.entity.KnowledgeEntity;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.KnowledgeService;
import com.bjfu.senzhi.service.SpeciesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;

/** 知识条目公开页：问答引用可点开，落到真实存在的知识条目。 */
@Controller
public class KnowledgePublicController {

    private final KnowledgeService knowledge;
    private final SpeciesService species;

    @Autowired
    public KnowledgePublicController(KnowledgeService knowledge, SpeciesService species) {
        this.knowledge = knowledge;
        this.species = species;
    }

    @GetMapping("/knowledge/{id}")
    public String detail(@PathVariable("id") Long id, Model model) {
        KnowledgeEntity entity = id == null || id <= 0 ? null : knowledge.getEntity(id);
        if (entity == null) throw new BizException(404, "知识条目不存在");
        model.addAttribute("entity", entity);
        if (entity.getSpeciesId() != null && entity.getSpeciesId() > 0) {
            try {
                model.addAttribute("species", species.detail(entity.getSpeciesId()));
            } catch (RuntimeException ignored) {
                model.addAttribute("species", null);
            }
        }
        model.addAttribute("related", knowledge.entitiesOf("KNOWLEDGE", entity.getId()));
        model.addAttribute("publicTitle", entity.getName());
        model.addAttribute("publicActive", "atlas");
        model.addAttribute("publicContent", "/WEB-INF/views/knowledge/detail_content.jsp");
        return "knowledge/detail";
    }
}
