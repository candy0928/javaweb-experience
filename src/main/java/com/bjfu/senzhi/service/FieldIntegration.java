package com.bjfu.senzhi.service;

import com.bjfu.senzhi.entity.Observation;
import java.util.List;

/**
 * 成员8的跨模块只读端口（待成员7/2/4适配）。不提供假数据或默认放行实现。
 * 区域坐标统一为 WGS84 闭合简单多边形 [[longitude,latitude],... ]。
 * 圆/矩形由区域模块转换为经验证的保守多边形；返回不可变版本。
 */
public interface FieldIntegration {
    Area area(Long workAreaId, Long surveySiteId, Long projectId, Long actorId);
    List<Long> managedOrganizations(Long actorId);
    /** 当前可执行的区域ID，用于列表、统计与详情保持同一权限范围。 */
    List<Long> executableAreas(Long actorId);
    /** 单位内可分派的作业人员，返回 id/name 供页面展示。 */
    default List<java.util.Map<String,Object>> workers(Long orgId){return java.util.Collections.emptyList();}
    default List<java.util.Map<String,Object>> speciesOptions(){return java.util.Collections.emptyList();}
    /** 新建草稿下拉：项目/区域/样点，按当前账号的授权单位过滤。 */
    default List<java.util.Map<String,Object>> projectOptions(Long actorId,boolean all){return java.util.Collections.emptyList();}
    default List<java.util.Map<String,Object>> areaOptions(Long projectId,Long actorId,boolean all){return java.util.Collections.emptyList();}
    default List<java.util.Map<String,Object>> siteOptions(Long actorId,boolean all){return java.util.Collections.emptyList();}
    boolean mayExecute(Long userId, Long orgId, Long workAreaId);
    boolean speciesExists(Long speciesId);
    /** 只统计真实、有效且已关联该观察的原始媒体，不能相信前端传数量。 */
    Media media(List<Observation> observations);

    /** 将已验收的观察附件登记为样本，参与任务验收事务。 */
    void registerSamples(Observation observation);
    /** 校验识别结果属于该用户且允许转存；不能仅相信前端传sourceId。 */
    boolean maySaveIdentification(Long sourceId, Long actorId);
    default Long identificationFile(Long sourceId,Long actorId){throw new com.bjfu.senzhi.exception.BizException(503,"识别结果转存服务未就绪");}
    /** 验证文件归属后关联观察附件；须参与调用方事务，重复关联幂等。 */
    void attach(Observation observation, List<Long> fileIds, Long actorId);
    /** 成员2文件服务验证真实格式并保存原件及观察关系；样本建档等待成员4写入契约，不能虚构sampleId。 */
    Long upload(Observation observation, java.io.InputStream content, long size, String filename, String mediaType, Long actorId);

    class Area {
        public Long orgId;
        public String version;
        public String boundaryJson;
        public boolean active;
    }
    class Media {
        public boolean available=true;
        public boolean isAvailable(){return available;}
        public int images;
        public int audio;
        /** fileId/sampleId/mediaType/previewPath/resultSource/expertConclusion；previewPath为受控下载的应用内绝对路径。 */
        public List<java.util.Map<String,Object>> items=new java.util.ArrayList<>();
        public List<java.util.Map<String,Object>> getItems(){return items;}
        public int getImages(){return images;}
        public int getAudio(){return audio;}
    }
}
