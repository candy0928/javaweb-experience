package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.mapper.FieldReferenceMapper;
import com.bjfu.senzhi.entity.Observation;
import com.bjfu.senzhi.exception.BizException;
import com.fasterxml.jackson.databind.*;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.*;

/** 真实区域、成员、物种与成员2文件/识别服务适配；样本写入待成员4交付。 */
@Service
public class FieldReferenceIntegration implements FieldIntegration {
    @Autowired private FieldReferenceMapper db;
    @Autowired private RoleService roles;
    @Autowired private com.bjfu.senzhi.service.identify.IdentifyFileService files;

    @Autowired
    private org.springframework.beans.factory.ObjectProvider<
                    com.bjfu.senzhi.service.identify.FileAccessService>
            fileAccess;

    @Autowired private IdentifyTaskService identifications;
    private final ObjectMapper json = new ObjectMapper();

    public List<Long> managedOrganizations(Long actor) {
        return roles.hasRole(actor, "ORG_MANAGER")
                ? db.organizations(actor)
                : Collections.<Long>emptyList();
    }

    public List<Long> executableAreas(Long actor) {
        return roles.hasRole(actor, "FIELD_WORKER")
                ? db.areas(actor)
                : Collections.<Long>emptyList();
    }

    public boolean mayExecute(Long user, Long org, Long area) {
        return user != null
                && org != null
                && area != null
                && roles.hasRole(user, "FIELD_WORKER")
                && db.member(user, org, area) > 0;
    }

    public Area area(Long id, Long site, Long project, Long actor) {
    	//把任务关联的作业区从数据库中取出来，并经过一系列校验，转换成下游唯一认得的格式
    	//没有返回实体类，因为它是多表join的结果
        Map<String, Object> row = db.area(id, project);
        if (row == null) return null;
        Long org = ((Number) row.get("orgId")).longValue();
        if (!roles.hasRole(actor, "SUPER_ADMIN") && !db.organizations(actor).contains(org))
            throw new BizException(403, "不在作业区所属单位内");
        if (site != null && db.site(site, id) == 0)
            throw new BizException(422, "样点不属于该区域，或不在所选分区内");
        Area a = new Area();
        a.orgId = org;
        a.active =
                "ACTIVE".equals(row.get("areaStatus"))
                        && "ACTIVE".equals(row.get("parentStatus"))
                        && "ACTIVE".equals(row.get("projectStatus"));
        a.version = String.valueOf(row.get("versionNo")) + "/parent:" + row.get("parentVersion");
        try {
            if ("CIRCLE".equals(row.get("boundaryType"))) {
                double lon = ((Number) row.get("longitude")).doubleValue(),
                        lat = ((Number) row.get("latitude")).doubleValue(),
                        radius = ((Number) row.get("radius")).doubleValue();
                FieldGeometry.coordinate(lon, lat);
                if (radius <= 0 || radius > 100000 || Math.abs(lat) > 80)
                    throw new IllegalArgumentException();
                List<double[]> ring = new ArrayList<>();
                //把“米”换算成地心角弧度
                //把中心点纬度、经度转化为弧度
                double angular = radius * 0.999 / 6371008.8,
                        phi = Math.toRadians(lat),
                        lam = Math.toRadians(lon);
                for (int k = 0; k < 72; k++) {
                    double theta = 2 * Math.PI * k / 72,
                            p =
                                    Math.asin(
                                            Math.sin(phi) * Math.cos(angular)
                                                    + Math.cos(phi)
                                                            * Math.sin(angular)
                                                            * Math.cos(theta));
                    double l =
                            lam
                                    + Math.atan2(
                                            Math.sin(theta) * Math.sin(angular) * Math.cos(phi),
                                            Math.cos(angular) - Math.sin(phi) * Math.sin(p));
                    ring.add(new double[] {Math.toDegrees(l), Math.toDegrees(p)});
                }
                //手动闭合
                ring.add(ring.get(0));
                a.boundaryJson = json.writeValueAsString(ring);
            } else {
                JsonNode g = json.readTree(String.valueOf(row.get("boundaryGeojson")));
                if (!"Polygon".equals(g.path("type").asText()) || g.path("coordinates").size() != 1)
                    throw new IllegalArgumentException();
                //取外环并转化为字符串
                a.boundaryJson = g.path("coordinates").get(0).toString();
            }
            //最终几何验收
            FieldGeometry.points(a.boundaryJson, true);
            return a;
        } catch (Exception ex) {
            throw new BizException(422, "区域边界无效或包含暂不支持的内环，请联系区域负责人");
        }
    }

    public boolean speciesExists(Long id) {
        return id != null && db.speciesTable() > 0 && db.species(id) > 0;
    }

    public List<Map<String, Object>> speciesOptions() {
        return db.speciesTable() > 0
                ? db.speciesOptions()
                : Collections.<Map<String, Object>>emptyList();
    }

    /** 新建草稿下拉选项：SQL 已按单位权限过滤，all=true 只给超管用。 */
    public List<Map<String, Object>> projectOptions(Long actor, boolean all) {
        return db.projectOptions(actor, all);
    }

    public List<Map<String, Object>> areaOptions(Long project, Long actor, boolean all) {
        return db.areaOptions(project, actor, all);
    }

    public List<Map<String, Object>> siteOptions(Long actor, boolean all) {
        return db.siteOptions(actor, all);
    }

    public List<Map<String, Object>> workers(Long org) {        List<Map<String, Object>> result = new ArrayList<>();
        //SQL先查本单位下、未删除、状态正常的用户和有效成员关系
        for (Map<String, Object> w : db.workers(org))
            if (roles.hasRole(((Number) w.get("id")).longValue(), "FIELD_WORKER")) result.add(w);
        return result;
    }

    @Autowired private com.bjfu.senzhi.service.SampleService samples;

    public void registerSamples(Observation observation) {
        Long reviewer = com.bjfu.senzhi.util.CurrentUser.id();
        //找到该观察真实关联的附件，不相信前端传来的文件数量
        for (com.bjfu.senzhi.dto.identify.RelatedFileView file :
                fileAccess.getObject().listRelated(reviewer, "OBSERVATION", observation.getId())) {
            String mediaType = file.getMediaType();
            //只把图像和音频登记为样本
            if ("IMAGE".equals(mediaType) || "AUDIO".equals(mediaType)) {
                samples.create(
                        observation.getSpeciesId(),
                        file.getFileId(),
                        mediaType,
                        "OBSERVATION",
                        observation.getId(),
                        observation.getUserId());
            }
        }
    }

    public Media media(List<Observation> observations) {
        Media m = new Media();
        Set<Long> seen = new HashSet<>();
        Long actor = com.bjfu.senzhi.util.CurrentUser.id();
        for (Observation o : observations) {
            List<com.bjfu.senzhi.dto.identify.RelatedFileView> files =
                    fileAccess.getObject().listRelated(actor, "OBSERVATION", o.getId());
            Map<Long, Long> sampleIds = new HashMap<>();
            if (!files.isEmpty() && "APPROVED".equals(o.getStatus())) {
                for (com.bjfu.senzhi.entity.SpeciesSample sample :
                        samples.listForObservation(o.getId())) {
                    sampleIds.put(sample.getFileId(), sample.getId());
                }
            }
            for (com.bjfu.senzhi.dto.identify.RelatedFileView row : files) {
                Long id = row.getFileId();
                if (!seen.add(id)) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("fileId", id);
                item.put("mediaType", row.getMediaType());
                item.put(
                        "previewPath",
                        "/api/file/biz/OBSERVATION/" + o.getId() + "/content?fileId=" + id);
                if ("IDENTIFY".equals(o.getSourceType()) && o.getSourceId() != null) {
                    Map<String, Object> evidence =
                            db.identificationEvidence(o.getSourceId(), o.getUserId(), id);
                    if (evidence != null) {
                        item.putAll(evidence);
                    }
                }
                if (sampleIds.containsKey(id)) {
                    item.put("sampleId", sampleIds.get(id));
                }
                m.items.add(item);
                if ("IMAGE".equals(row.getMediaType())) m.images++;
                else if ("AUDIO".equals(row.getMediaType())) m.audio++;
            }
        }
        return m;
    }

    public Long identificationFile(Long id, Long actor) {
        if (actor == null || !actor.equals(com.bjfu.senzhi.util.CurrentUser.id()))
            throw new BizException(403, "识别结果操作人不匹配");
        if (id == null || id < 1) throw new BizException(422, "识别结果编号无效");
        Long taskId = db.identificationTask(id, actor);
        if (taskId == null) throw new BizException(404, "识别结果不存在或无权访问");
        com.bjfu.senzhi.dto.identify.IdentifyTaskDetail detail = identifications.detailMine(taskId);
        if (!"SUCCESS".equals(detail.task.status)) throw new BizException(409, "识别尚未成功，不能转存");
        boolean found = false;
        for (com.bjfu.senzhi.entity.identify.IdentifyResult r : detail.results)
            if (id.equals(r.id)) found = true;
        if (!found) throw new BizException(404, "识别结果不存在或无权访问");
        files.metadataMine(actor, detail.task.fileId);
        return detail.task.fileId;
    }

    public boolean maySaveIdentification(Long id, Long actor) {
        return identificationFile(id, actor) != null;
    }

    public void attach(Observation o, List<Long> ids, Long actor) {
        if (!actor.equals(o.getUserId())) throw new BizException(403, "只能绑定本人观察附件");
        for (Long id : new TreeSet<Long>(ids)) files.bind(id, "OBSERVATION", o.getId(), actor);
    }

    public Long upload(
            Observation o,
            java.io.InputStream content,
            long size,
            String name,
            String type,
            Long actor) {
        try {
            String mime =
                    name.toLowerCase(java.util.Locale.ROOT).endsWith(".png")
                            ? "image/png"
                            : name.toLowerCase(java.util.Locale.ROOT).endsWith(".wav")
                                    ? "audio/wav"
                                    : "AUDIO".equals(type) ? "audio/mpeg" : "image/jpeg";
            com.bjfu.senzhi.dto.identify.FileView file =
                    files.upload(actor, name, mime, content, size);
            if (!type.equals(file.getMediaType())) throw new BizException(422, "文件类型与选择不一致");
            attach(o, Collections.singletonList(file.getFileId()), actor);
            return file.getFileId();
        } catch (java.io.IOException e) {
            throw new BizException(500, "附件写入失败，请重试");
        }
    }
}
