package com.bjfu.senzhi.controller.species;

import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.dto.species.KnowledgeRelationView;
import com.bjfu.senzhi.entity.KnowledgeEntity;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.KnowledgeService;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 知识引用接口（owner：成员4，联调对象：成员5 问答模块）。
 *
 * <p>对《知识引用接口契约草案》四条的落位：</p>
 * <ol>
 *   <li>知识实体检索：GET /api/knowledge/entities?keyword=&amp;type=&amp;limit=
 *       ——名称优先、简介次之；也可直接注入 KnowledgeService.searchEntities 走进程内调用</li>
 *   <li>知识实体详情：GET /api/knowledge/entities/{id}——含类型/挂接/来源</li>
 *   <li>知识关系查询：GET /api/knowledge/relations?subjectType=&amp;subjectRefId=
 *       （或按实体 entityId=），两侧名称已解析、真实 ID 可回溯</li>
 *   <li>可见性与删除过滤：实体 deleted=0；关系 deleted=0 且 audit_status='APPROVED'
 *       ——见 KnowledgeService 接口注释（最终口径）</li>
 * </ol>
 *
 * <p>answer_reference.ref_type 建议：引用物种时 ref_type='SPECIES'、ref_id=species.id；
 * 引用知识条目时 ref_type='KNOWLEDGE'、ref_id=knowledge_entity.id（与状态字典 §5 一致）。</p>
 */
@Controller
public class KnowledgeApiController {

    private final KnowledgeService knowledgeService;

    public KnowledgeApiController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    /* ==================== 1. 知识实体检索 ==================== */

    @GetMapping("/api/knowledge/entities")
    @ResponseBody
    public Result<List<KnowledgeEntity>> searchEntities(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        return Result.ok(knowledgeService.searchEntities(keyword, type, limit));
    }

    /* ==================== 2. 知识实体详情 ==================== */

    @GetMapping("/api/knowledge/entities/{id}")
    @ResponseBody
    public Result<Map<String, Object>> entityDetail(@PathVariable("id") String id) {
        Long entityId = SpeciesRequest.parseId(id);
        KnowledgeEntity entity = knowledgeService.getEntity(entityId);
        if (entity == null) {
            throw new BizException(404, "知识条目不存在或已删除");
        }
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("id", entity.getId());
        data.put("entityType", entity.getEntityType());
        data.put("entityTypeLabel", entity.getEntityTypeLabel());
        data.put("name", entity.getName());
        data.put("intro", entity.getIntro());
        data.put("speciesId", entity.getSpeciesId());
        data.put("taxonNodeId", entity.getTaxonNodeId());
        data.put("source", entity.getSource());
        return Result.ok(data);
    }

    /* ==================== 3. 知识关系查询 ==================== */

    @GetMapping("/api/knowledge/relations")
    @ResponseBody
    public Result<List<KnowledgeRelationView>> relations(
            @RequestParam(value = "subjectType", required = false) String subjectType,
            @RequestParam(value = "subjectRefId", required = false) String subjectRefId,
            @RequestParam(value = "entityId", required = false) String entityId) {
        if (entityId != null && !entityId.trim().isEmpty()) {
            Long id = SpeciesRequest.parseId(entityId);
            return Result.ok(knowledgeService.relationsOf("ENTITY", id));
        }
        if (subjectType == null || subjectType.trim().isEmpty()
                || subjectRefId == null || subjectRefId.trim().isEmpty()) {
            throw new BizException(422, "请提供 entityId，或 subjectType + subjectRefId");
        }
        Long refId = SpeciesRequest.parseId(subjectRefId);
        return Result.ok(knowledgeService.relationsOf(subjectType.trim(), refId));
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
