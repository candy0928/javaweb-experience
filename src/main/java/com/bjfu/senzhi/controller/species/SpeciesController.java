package com.bjfu.senzhi.controller.species;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.dto.species.KnowledgeRelationView;
import com.bjfu.senzhi.dto.species.TaxonNodeView;
import com.bjfu.senzhi.entity.KnowledgeEntity;
import com.bjfu.senzhi.entity.Species;
import com.bjfu.senzhi.entity.TaxonNode;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.KnowledgeService;
import com.bjfu.senzhi.service.SampleService;
import com.bjfu.senzhi.service.SpeciesService;
import com.bjfu.senzhi.service.TaxonService;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 物种图鉴 Controller（owner：成员4）。
 *
 * <p>路由清单（组长 2026-12-03 要求）：/species/list、/species/{id}、
 * /taxon/children、/taxon/search；另附 /api/species/** JSON 面供首页推荐卡
 * 与其他模块集成。图鉴页面游客可看（spring-mvc.xml 白名单 /species/**），
 * /taxon/** 与 /api/** 未在白名单内，默认要求登录——基座如需游客调用分类树，
 * 可用已注册的 /species/taxon/** 等价地址（白名单内）。</p>
 *
 * <p>片段契约（给成员3 master-detail.js）：
 * ?fragment=1 只返回右栏片段，?fragment=tree 只返回左树片段。</p>
 */
@Controller
public class SpeciesController {

    private static final String FRAGMENT_TREE = "tree";

    private final SpeciesService speciesService;
    private final TaxonService taxonService;
    private final KnowledgeService knowledgeService;
    private final SampleService sampleService;

    public SpeciesController(SpeciesService speciesService, TaxonService taxonService,
                             KnowledgeService knowledgeService, SampleService sampleService) {
        this.speciesService = speciesService;
        this.taxonService = taxonService;
        this.knowledgeService = knowledgeService;
        this.sampleService = sampleService;
    }

    /* ==================== 页面：图鉴列表（游客可看） ==================== */

    @GetMapping("/species/list")
    public String list(@RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "category", required = false) String category,
                       @RequestParam(value = "taxonId", required = false) String taxonId,
                       @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                       @RequestParam(value = "fragment", required = false) String fragment,
                       HttpServletRequest request, Model model) {
        Long nodeId = SpeciesRequest.parseOptionalId(taxonId);
        // 任务书 3(2)：中文名/学名搜索要能定位分类节点并展开祖先路径。
        // 左栏不放搜索框（避免两个搜索入口），改为右栏关键词命中分类节点时自动展开、高亮该节点。
        // 关键词命中节点时优先定位（覆盖链接/表单带入的旧 taxonId）；未命中则沿用原 taxonId 组合筛选。
        com.bjfu.senzhi.dto.species.TaxonNodeView matchedTaxon = null;
        if (keyword != null && !keyword.trim().isEmpty()) {
            java.util.List<com.bjfu.senzhi.dto.species.TaxonNodeView> hits = taxonService.search(keyword.trim(), 5);
            for (com.bjfu.senzhi.dto.species.TaxonNodeView hit : hits) {
                if (keyword.trim().equalsIgnoreCase(safeName(hit))) {
                    matchedTaxon = hit;
                    break;
                }
            }
            if (matchedTaxon == null && hits.size() == 1) {
                matchedTaxon = hits.get(0);
            }
            if (matchedTaxon != null) {
                nodeId = matchedTaxon.getId();
            }
        }
        PageQuery query = new PageQuery(pageNum, pageSize);
        PageResult<Species> page = speciesService.page(keyword, category, nodeId, query);

        String fragmentUrl = fragmentUrl(request);
        model.addAttribute("page", page);
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        model.addAttribute("listBasePath", "/species/list");
        Map<String, String> filters = new LinkedHashMap<String, String>();
        if (keyword != null && !keyword.trim().isEmpty()) filters.put("keyword", keyword.trim());
        if (category != null && !category.isEmpty()) filters.put("category", category);
        if (nodeId != null) filters.put("taxonId", nodeId.toString());
        model.addAttribute("listFilters", filters);
        model.addAttribute("listFilterEnabled", true);
        model.addAttribute("listKeywordLabel", "中文名 / 学名");
        model.addAttribute("categories", StatusDict.options(StatusDict.SPECIES_CATEGORY));
        model.addAttribute("fragmentBase", fragmentUrl);
        if (nodeId != null) {
            List<TaxonNode> path = taxonService.pathOf(nodeId);
            model.addAttribute("currentTaxon", path.isEmpty() ? null : path.get(0));
            model.addAttribute("currentTaxonCount", taxonService.childSpeciesCount(nodeId));
        }
        if (matchedTaxon != null) {
            model.addAttribute("matchedTaxon", matchedTaxon);
            model.addAttribute("matchedTaxonName", safeName(matchedTaxon));
        }
        if (FRAGMENT_TREE.equals(fragment)) {
            prepareTree(model, request, nodeId, null);
            return "species/tree_content";
        }
        if (isFragment(fragment)) {
            return "species/list_content";
        }
        model.addAttribute("publicTitle", "物种图鉴");
        model.addAttribute("publicActive", "atlas");
        prepareTree(model, request, nodeId, null);
        return "species/list";
    }

    /* ==================== 页面：物种详情（游客可看） ==================== */

    @GetMapping("/species/{id}")
    public String detail(@PathVariable("id") String id,
                         @RequestParam(value = "fragment", required = false) String fragment,
                         HttpServletRequest request, Model model) {
        Long speciesId = SpeciesRequest.parseId(id);
        Species species = speciesService.detail(speciesId);
        prepareDetailModel(speciesId, species, model, request);
        if (isFragment(fragment)) {
            return "species/detail_content";
        }
        model.addAttribute("publicTitle", species.getNameCn());
        model.addAttribute("publicActive", "atlas");
        prepareTree(model, request, null, speciesId);
        return "species/detail";
    }

    private void prepareDetailModel(Long speciesId, Species species, Model model,
                                   HttpServletRequest request) {
        long imageCount = sampleService.countBySpecies(speciesId, "IMAGE");
        long audioCount = sampleService.countBySpecies(speciesId, "AUDIO");
        List<KnowledgeRelationView> relations = knowledgeService.relationsOf("SPECIES", speciesId);
        List<KnowledgeEntity> entities = knowledgeService.entitiesOf("SPECIES", speciesId);
        List<TaxonNode> path = (species.getTaxonNodeId() == null)
                ? java.util.Collections.<TaxonNode>emptyList()
                : taxonService.pathOf(species.getTaxonNodeId());
        model.addAttribute("species", species);
        // 从详情返回列表时带回所属分类节点，保留左树展开与高亮（任务书 4(2)）
        model.addAttribute("taxonIdForBack", species.getTaxonNodeId());
        model.addAttribute("imageCount", imageCount);   // 没有样本也要显示 0，不能省略
        model.addAttribute("audioCount", audioCount);
        model.addAttribute("relations", relations);
        model.addAttribute("entities", entities);
        // 知识关系图谱（2026-12-05 P2 卡点）：服务端 SVG，SPECIES 节点可跳物种详情，
        // OBSERVATION 节点跳观察列表；无关系时不输出图谱区
        model.addAttribute("knowledgeGraphSvg",
                KnowledgeGraphRenderer.render(species, relations, request.getContextPath()));
        model.addAttribute("taxonPath", path);          // 叶 → 根，页面反序显示面包屑
        Long viewer = SpeciesRequest.viewer();
        boolean favorited = (viewer == null) ? false : speciesService.isFavorited(viewer, speciesId);
        model.addAttribute("favorited", favorited);
        model.addAttribute("loggedIn", viewer != null);
        if (viewer != null) {
            // 收藏表单 CSRF token（游客无表单，不生成）
            model.addAttribute("csrfToken", SpeciesRequest.csrf(request));
        }
    }

    /* ==================== JSON：分类树（默认要求登录；游客走 /species/taxon/**） ==================== */

    @GetMapping({"/taxon/children", "/species/taxon/children"})
    @ResponseBody
    public Result<List<TaxonNodeView>> children(
            @RequestParam(value = "parentId", required = false) String parentId) {
        Long nodeId = SpeciesRequest.parseOptionalId(parentId);
        return Result.ok(taxonService.children(nodeId));
    }

    @GetMapping({"/taxon/search", "/species/taxon/search"})
    @ResponseBody
    public Result<List<TaxonNodeView>> search(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        return Result.ok(taxonService.search(keyword, limit));
    }

    /* ==================== JSON：物种（首页推荐卡/其他模块集成） ==================== */

    @GetMapping("/api/species/top")
    @ResponseBody
    public Result<List<Species>> top(@RequestParam(value = "limit", defaultValue = "6") int limit) {
        return Result.ok(speciesService.findTop(limit));
    }

    @GetMapping("/api/species/list")
    @ResponseBody
    public Result<PageResult<Species>> apiList(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "taxonId", required = false) String taxonId,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        Long nodeId = SpeciesRequest.parseOptionalId(taxonId);
        return Result.ok(speciesService.page(keyword, category, nodeId, new PageQuery(pageNum, pageSize)));
    }

    @GetMapping("/api/species/{id}")
    @ResponseBody
    public Result<Map<String, Object>> apiDetail(@PathVariable("id") String id) {
        Long speciesId = SpeciesRequest.parseId(id);
        Species species = speciesService.detail(speciesId);
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("id", species.getId());
        data.put("nameCn", species.getNameCn());
        data.put("nameLatin", species.getNameLatin());
        data.put("category", species.getCategory());
        data.put("categoryLabel", species.getCategoryLabel());
        data.put("classPath", species.getClassPath());
        data.put("habitat", species.getHabitat());
        data.put("morphology", species.getMorphology());
        data.put("intro", species.getIntro());
        data.put("protectionLevel", species.getProtectionLevel());
        data.put("protectionLevelLabel", species.getProtectionLevelLabel());
        data.put("source", species.getSource());
        data.put("imageCount", sampleService.countBySpecies(speciesId, "IMAGE"));
        data.put("audioCount", sampleService.countBySpecies(speciesId, "AUDIO"));
        return Result.ok(data);
    }

    /* ==================== 异常处理（模式与 PostController 一致） ==================== */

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

    /* ==================== 私有辅助 ==================== */

    /** fragment 参数判定（包内共享：FavoriteController 片段页同样支持） */
    static boolean isFragment(String fragment) {
        return "1".equals(fragment) || "true".equalsIgnoreCase(fragment);
    }

    /** 左树模型：整树 HTML + 计数（tree_content.jsp / 完整页共用） */
    /** 分类节点展示名：优先中文名，其次学名 */
    private static String safeName(Object node) {
        if (node == null) {
            return "";
        }
        String cn = null;
        String latin = null;
        if (node instanceof TaxonNode) {
            cn = ((TaxonNode) node).getNameCn();
            latin = ((TaxonNode) node).getNameLatin();
        } else if (node instanceof com.bjfu.senzhi.dto.species.TaxonNodeView) {
            com.bjfu.senzhi.dto.species.TaxonNodeView view = (com.bjfu.senzhi.dto.species.TaxonNodeView) node;
            cn = view.getNameCn();
            latin = view.getNameLatin();
        }
        return cn == null || cn.trim().isEmpty() ? (latin == null ? "" : latin) : cn.trim();
    }

    private void prepareTree(Model model, HttpServletRequest request,
                             Long selectedTaxonId, Long selectedSpeciesId) {
        List<TaxonNode> nodes = taxonService.allNodes();
        Map<Long, Long> counts = taxonService.speciesCountByNode();
        model.addAttribute("treeHtml", TaxonTreeRenderer.render(nodes, counts, request.getContextPath(),
                selectedTaxonId, selectedSpeciesId));
        model.addAttribute("taxonTotal", taxonService.count());
        model.addAttribute("speciesTotal", speciesService.count());
    }

    /** 当前请求去掉 fragment 参数后的地址（片段内分页/筛选链接用） */
    private static String fragmentUrl(HttpServletRequest request) {
        String qs = request.getQueryString();
        if (qs == null || qs.isEmpty()) {
            return request.getRequestURI();
        }
        qs = qs.replace("fragment=1", "").replace("fragment=true", "").replace("fragment=tree", "");
        qs = qs.replace("&&", "&");
        if (qs.startsWith("&")) {
            qs = qs.substring(1);
        }
        if (qs.endsWith("&")) {
            qs = qs.substring(0, qs.length() - 1);
        }
        return qs.isEmpty() ? request.getRequestURI() : request.getRequestURI() + "?" + qs;
    }
}
