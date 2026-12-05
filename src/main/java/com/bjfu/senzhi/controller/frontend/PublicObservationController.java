package com.bjfu.senzhi.controller.frontend;

import com.bjfu.senzhi.mapper.PublicObservationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * 公开观察列表（任务书 3(3)）：游客可看经审核且选择公开的观察记录。
 *
 * <p>隐私边界：只返回 status=APPROVED 且 public_scope=PUBLIC 的记录；
 * 精确经纬度不下发，只展示生境、日期与记录人姓名。</p>
 */
@Controller
public class PublicObservationController {

    @Autowired
    private PublicObservationMapper publicObservationMapper;

    @GetMapping("/observations")
    public String observations(@RequestParam(value = "speciesId", required = false) Long speciesId,
                               Model model) {
        List<Map<String, Object>> rows = publicObservationMapper.selectPublic(speciesId, 60);
        model.addAttribute("publicTitle", "观察记录");
        model.addAttribute("publicActive", "observations");
        model.addAttribute("observations", rows);
        model.addAttribute("speciesId", speciesId);
        return "frontend/observation_page";
    }
}
