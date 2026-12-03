package com.bjfu.senzhi.controller.species;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.dto.species.FavoriteRow;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.SpeciesService;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 物种收藏 Controller（owner：成员4）。
 *
 * <p>路由清单（组长 2026-12-03 要求）：/my/favorites、/api/species/{id}/favorite。
 * /my/favorites 不在公开白名单，登录才能访问；收藏写操作校验 CSRF。
 * 另提供表单版 POST /species/{id}/favorite 作为无 JS 回退（POST 后回详情页）。</p>
 */
@Controller
public class FavoriteController {

    private final SpeciesService speciesService;

    public FavoriteController(SpeciesService speciesService) {
        this.speciesService = speciesService;
    }

    /* ==================== 我的收藏（登录） ==================== */

    @GetMapping("/my/favorites")
    public String favorites(@RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                           @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                           @RequestParam(value = "fragment", required = false) String fragment,
                           HttpServletRequest request, Model model) {
        Long userId = SpeciesRequest.actor();
        PageResult<FavoriteRow> page = speciesService.pageFavorites(userId, new PageQuery(pageNum, pageSize));
        model.addAttribute("page", page);
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        model.addAttribute("listBasePath", "/my/favorites");
        model.addAttribute("listFilters", new LinkedHashMap<String, String>());
        model.addAttribute("csrfToken", SpeciesRequest.csrf(request));
        if (SpeciesController.isFragment(fragment)) {
            return "species/favorites_content";
        }
        model.addAttribute("publicTitle", "我的收藏");
        model.addAttribute("publicActive", "atlas");
        return "species/favorites";
    }

    /* ==================== 收藏切换 ==================== */

    /** JSON 版（master-detail.js / 详情页 fetch 用），请求头带 X-CSRF-Token 或表单带 csrfToken */
    @PostMapping("/api/species/{id}/favorite")
    @ResponseBody
    public Result<Map<String, Object>> toggleApi(@PathVariable("id") String id,
                                                 HttpServletRequest request) {
        SpeciesRequest.verifyCsrf(request);
        Long userId = SpeciesRequest.actor();
        Long speciesId = SpeciesRequest.parseId(id);
        boolean favorited = speciesService.toggleFavorite(userId, speciesId);
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("id", speciesId);
        data.put("favorited", favorited);
        return Result.ok(data);
    }

    /** 表单版回退（无 JS 直接 POST），完成后跳回详情页 */
    @PostMapping("/species/{id}/favorite")
    public String toggleForm(@PathVariable("id") String id, HttpServletRequest request,
                             RedirectAttributes redirect) {
        SpeciesRequest.verifyCsrf(request);
        Long userId = SpeciesRequest.actor();
        Long speciesId = SpeciesRequest.parseId(id);
        boolean favorited = speciesService.toggleFavorite(userId, speciesId);
        redirect.addFlashAttribute("notice", favorited ? "已加入收藏" : "已取消收藏");
        return "redirect:/species/" + speciesId;
    }

    /* ==================== 异常处理 ==================== */

    @ExceptionHandler(BizException.class)
    public Object handleBiz(BizException e, HttpServletRequest request) {
        return SpeciesRequest.error(e, request);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class,
            org.springframework.web.bind.MissingServletRequestParameterException.class,
            org.springframework.web.bind.MethodArgumentNotValidException.class,
            org.springframework.validation.BindException.class,
            org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
    public Object handleInvalidInput(HttpServletRequest request) {
        return handleBiz(new BizException(422, "请求格式或参数不正确"), request);
    }
}
