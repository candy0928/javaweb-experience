package com.bjfu.senzhi.util;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 状态字典：把数据库里的英文状态值翻译成中文，全站唯一入口。
 *
 * <p><b>为什么要这个类</b>：8 个人 8 个模块，如果每个页面自己写
 * {@code if ("REVIEW".equals(status)) out.print("待审核")}，
 * 同一个状态会出现"待审核/审核中/待审"三种中文，验收时一眼就看出不专业。</p>
 *
 * <p><b>两个用法</b></p>
 * <pre>
 * // ① 服务端/导出
 * String cn = StatusDict.label(StatusDict.POST, "REVIEW");       // 待审核
 *
 * // ② JSP（推荐）：实体里加一行 getStatusLabel()
 * //    实体：
 * //    public String getStatusLabel() { return StatusDict.label(StatusDict.POST, status); }
 * //    JSP：
 * //    &lt;c:out value="${post.statusLabel}"/&gt;
 * </pre>
 *
 * <p><b>约定</b>：取值以仓库《状态字典.md》为准；新增或修改状态值必须同时改
 * 状态字典.md、建表脚本注释、本类、页面文案四处，由组长统一改。</p>
 */
public final class StatusDict {

    /* ==================== 域（与状态字典.md 的分组一一对应） ==================== */

    public static final String USER = "USER";                       // sys_user.status
    public static final String USER_ROLE = "USER_ROLE";             // sys_user_role.status
    public static final String ORG = "ORG";                         // sys_org.status
    public static final String ORG_MEMBER = "ORG_MEMBER";           // sys_org_member.status
    public static final String CERT = "CERT";                       // expert_profile.cert_status
    public static final String SPECIES_CATEGORY = "SPECIES_CATEGORY"; // species.category
    public static final String AUDIT = "AUDIT";                     // species/knowledge 的 audit_status
    public static final String MEDIA = "MEDIA";                     // file_info.media_type
    public static final String ACCESS_SCOPE = "ACCESS_SCOPE";       // file_info.access_scope
    public static final String SAMPLE_STATUS = "SAMPLE_STATUS";     // species_sample.sample_status
    public static final String IDENTIFY_TASK = "IDENTIFY_TASK";     // identify_task.status
    public static final String IDENTIFY_TYPE = "IDENTIFY_TYPE";     // identify_task.task_type
    public static final String CALL_MODE = "CALL_MODE";             // identify_task.call_mode
    public static final String RESULT_SOURCE = "RESULT_SOURCE";     // identify_result.result_source
    public static final String OBSERVATION = "OBSERVATION";         // observation.status
    public static final String OBS_SOURCE = "OBS_SOURCE";           // observation.source_type
    public static final String PUBLIC_SCOPE = "PUBLIC_SCOPE";       // observation.public_scope
    public static final String VERIFICATION = "VERIFICATION";       // verification.conclusion
    public static final String LOCATION_SOURCE = "LOCATION_SOURCE"; // *.location_source
    public static final String CHAT_MSG = "CHAT_MSG";               // chat_message.msg_type
    public static final String ANSWER_MODE = "ANSWER_MODE";         // chat_message.answer_mode
    public static final String REF_TYPE = "REF_TYPE";               // answer_reference.ref_type
    public static final String QUESTION = "QUESTION";               // expert_question.status
    public static final String REPLY_TYPE = "REPLY_TYPE";           // expert_reply.reply_type
    public static final String KNOWLEDGE_ENTITY_TYPE = "KNOWLEDGE_ENTITY_TYPE"; // knowledge_entity.entity_type
    public static final String KNOWLEDGE_RELATION = "KNOWLEDGE_RELATION";       // knowledge_relation.relation_type
    public static final String PROTECTION_LEVEL = "PROTECTION_LEVEL";           // species.protection_level
    public static final String POST_CATEGORY = "POST_CATEGORY";     // post.category
    public static final String POST = "POST";                       // post.status
    public static final String COMMENT = "COMMENT";                 // post_comment.status
    public static final String REPORT = "REPORT";                   // report_record.status
    public static final String REVIEW_RESULT = "REVIEW_RESULT";     // content_review.result
    public static final String AREA = "AREA";                       // work_area.status
    public static final String BOUNDARY = "BOUNDARY";               // work_area.boundary_type
    public static final String PROJECT = "PROJECT";                 // survey_project.status
    public static final String WORK_AREA_NODE = "WORK_AREA_NODE";    // work_area.node_type
    public static final String TASK = "TASK";                       // field_task.status
    public static final String EXEC_TYPE = "EXEC_TYPE";             // field_task.exec_type
    public static final String PRIORITY = "PRIORITY";               // field_task.priority
    public static final String POINT_TYPE = "POINT_TYPE";           // task_plan_point.point_type
    public static final String CHECK_RESULT = "CHECK_RESULT";       // point_check.result
    public static final String FLIGHT = "FLIGHT";                   // task_flight_log.status
    public static final String ACCEPTANCE = "ACCEPTANCE";           // task_acceptance.result

    /* ==================== 字典本体 ==================== */

    private static final Map<String, Map<String, String>> DICT;

    static {
        Map<String, Map<String, String>> d = new LinkedHashMap<String, Map<String, String>>();

        d.put(USER, dict("ENABLED", "正常", "DISABLED", "已禁用", "LOCKED", "已锁定"));
        d.put(USER_ROLE, dict("ACTIVE", "生效", "REVOKED", "已撤销"));
        d.put(ORG, dict("ACTIVE", "启用", "INACTIVE", "停用"));
        d.put(ORG_MEMBER, dict("ACTIVE", "在岗", "LEFT", "已离岗"));

        // 专家认证：REVOKED 为评审新增（C16/R1），用于"撤销资格"
        d.put(CERT, dict("PENDING", "待审核", "APPROVED", "已认证",
                "REJECTED", "已驳回", "REVOKED", "已撤销"));

        d.put(SPECIES_CATEGORY, dict("ANIMAL", "动物", "PLANT", "植物", "OTHER", "其他"));
        d.put(AUDIT, dict("PENDING", "待审核", "APPROVED", "已发布",
                "REJECTED", "已驳回", "OFFLINE", "已下架"));
        d.put(MEDIA, dict("IMAGE", "图像", "AUDIO", "音频", "VIDEO", "视频", "DOC", "文档"));
        d.put(ACCESS_SCOPE, dict("PUBLIC", "公开", "AUTH", "登录可见", "PRIVATE", "仅本人"));
        d.put(SAMPLE_STATUS, dict("UNIDENTIFIED", "待鉴定", "IDENTIFIED", "已关联物种"));

        d.put(IDENTIFY_TASK, dict("PENDING", "待处理", "PROCESSING", "处理中",
                "SUCCESS", "成功", "FAILED", "失败"));
        d.put(IDENTIFY_TYPE, dict("ANIMAL_ID", "动物识别", "PLANT_ID", "植物识别",
                "INDIVIDUAL_MATCH", "个体比对", "UAV_COUNT", "无人机计数", "SOUND_ID", "声音辨识"));
        d.put(CALL_MODE, dict("SIMULATED", "模拟接口", "REMOTE_API", "外部服务"));
        // 模拟结果必须显著标注，页面直接用这个中文
        d.put(RESULT_SOURCE, dict("SIMULATED", "模拟结果", "MODEL", "模型结果", "EXPERT", "专家结论"));

        d.put(OBSERVATION, dict("DRAFT", "草稿", "SUBMITTED", "已提交",
                "CORRECTING", "需补正", "APPROVED", "已通过"));
        d.put(OBS_SOURCE, dict("IDENTIFY", "识图转存", "FIELD", "野外采集", "MANUAL", "手工录入"));
        d.put(PUBLIC_SCOPE, dict("PRIVATE", "仅本人", "ORG", "本单位", "PUBLIC", "公开"));
        d.put(VERIFICATION, dict("CONFIRMED", "确认", "NEED_SUPPLEMENT", "需补充材料",
                "UNCERTAIN", "暂不能确定"));
        d.put(LOCATION_SOURCE, dict("GPS", "GPS 定位", "MAP_PICK", "地图选点",
                "MANUAL", "手工输入", "SIMULATED", "测试模拟"));

        d.put(CHAT_MSG, dict("USER", "用户提问", "BOT", "机器人回答"));
        d.put(ANSWER_MODE, dict("TEMPLATE", "模板生成", "KEYWORD", "关键词匹配",
                "REMOTE_MODEL", "外部模型"));
        // GUIDE 已删除（评审 C14），只有物种与知识条目
        d.put(REF_TYPE, dict("SPECIES", "物种", "KNOWLEDGE", "知识条目"));
        d.put(QUESTION, dict("UNASSIGNED", "待分配", "ASSIGNED", "待接收",
                "IN_PROGRESS", "处理中", "NEED_SUPPLEMENT", "待补充",
                "ANSWERED", "已答复", "CLOSED", "已关闭"));
        d.put(REPLY_TYPE, dict("ANSWER", "正式答复", "ASK_SUPPLEMENT", "要求补充"));
        d.put("NOTIFY", dict(
                "TASK_ASSIGN", "任务分派",
                "SUPPLEMENT", "需补充材料",
                "SUPPLEMENT_DONE", "已补充材料",
                "REPLY", "专家已答复",
                "REVIEW_RETURN", "审核退回",
                "EXPERT_AUDIT", "专家认证审核",
                "EXPERT_ASSIGN", "专家问题分派",
                "EXPERT_CLOSE", "专家问题关闭",
                "EXPERT_REAUDIT", "专家复审",
                "REPORT_HANDLE", "举报处理"));

        d.put(KNOWLEDGE_ENTITY_TYPE, dict("HABITAT", "生境", "FOOD", "食物",
                "BEHAVIOR", "行为", "REGION", "地区", "OTHER", "其他"));
        d.put(KNOWLEDGE_RELATION, dict("HABITAT", "栖息于", "FOOD", "取食",
                "DISTRIBUTION", "分布于", "BEHAVIOR", "行为", "OBSERVATION", "关联观察"));
        d.put(PROTECTION_LEVEL, dict("NATIONAL_1", "国家一级", "NATIONAL_2", "国家二级",
                "THREE_BENEFICIAL", "三有名录"));
        d.put(POST_CATEGORY, dict("OBSERVATION_NOTE", "观察笔记", "SCIENCE", "科普分享",
                "ASK_ID", "求鉴定"));
        d.put(POST, dict("DRAFT", "草稿", "REVIEW", "待审核", "PUBLISHED", "已发布",
                "REVISION_REVIEW", "修订待审", "REJECTED", "退回修改", "OFFLINE", "已下架"));
        d.put(COMMENT, dict("PUBLISHED", "已发布", "OFFLINE", "已隐藏"));
        d.put(REPORT, dict("PENDING", "待处理", "ACCEPTED", "成立", "REJECTED", "不成立"));
        d.put(REVIEW_RESULT, dict("PASS", "通过", "REJECT", "退回", "OFFLINE", "下架"));

        d.put(AREA, dict("ACTIVE", "启用", "INACTIVE", "停用"));
        d.put(BOUNDARY, dict("POLYGON", "多边形", "RECTANGLE", "矩形", "CIRCLE", "圆形"));
        // 成员7 裁定新增：项目状态沿用 ACTIVE/INACTIVE（与 sys_org 口径一致）
        d.put(PROJECT, dict("ACTIVE", "进行中", "INACTIVE", "已停用"));
        // 成员7 裁定新增：作业区节点类型（不是状态，但同样要翻译成中文）
        d.put(WORK_AREA_NODE, dict("AREA", "区域", "ZONE", "分区"));
        // 9 个值对应 9 个标签，别把待接收/待开始写反
        d.put(TASK, dict("DRAFT", "草稿", "UNASSIGNED", "待分派", "PUBLISHED", "待接收",
                "STARTED", "待开始", "EXECUTING", "进行中", "SUBMITTED", "待验收",
                "CORRECTING", "需补正", "COMPLETED", "已完成", "CANCELLED", "已取消"));
        d.put(EXEC_TYPE, dict("GROUND", "地面走查", "UAV", "无人机巡查"));
        d.put(PRIORITY, dict("LOW", "低", "NORMAL", "普通", "HIGH", "高"));
        d.put(POINT_TYPE, dict("WALK", "走查点", "TAKEOFF", "起飞点", "LANDING", "降落点"));
        d.put(CHECK_RESULT, dict("ARRIVED", "到达", "OUT_OF_RANGE", "越界",
                "ACCURACY_LOW", "精度不足", "MANUAL_EXCEPTION", "人工例外"));
        d.put(FLIGHT, dict("PLANNED", "计划", "FLYING", "执行中",
                "FINISHED", "完成", "ABORTED", "中止"));
        d.put(ACCEPTANCE, dict("PASS", "通过", "RETURN", "退回补正"));

        DICT = Collections.unmodifiableMap(d);
    }

    private StatusDict() {
    }

    /**
     * 值 → 中文。找不到时**返回原值**，不抛异常、不返回 null，
     * 避免一个脏数据把整页渲染搞崩（但会由 {@link #isValid} 暴露出来便于排查）。
     */
    public static String label(String domain, String value) {
        if (value == null || value.isEmpty()) {
            return "-";
        }
        Map<String, String> m = DICT.get(domain);
        if (m == null) {
            return value;
        }
        String cn = m.get(value);
        return (cn == null) ? value : cn;
    }

    /** 某个域的全部取值 → 中文，**保持声明顺序**，用于下拉框 {@code <c:forEach>} */
    public static Map<String, String> options(String domain) {
        Map<String, String> m = DICT.get(domain);
        return (m == null) ? Collections.<String, String>emptyMap() : m;
    }

    /** 校验：前端传上来的状态值是不是合法值（写操作入口调用） */
    public static boolean isValid(String domain, String value) {
        Map<String, String> m = DICT.get(domain);
        return m != null && value != null && m.containsKey(value);
    }

    /** 是否为未知值（用于记日志告警，帮助发现"有人自己发明了状态"） */
    public static boolean isUnknown(String domain, String value) {
        return !isValid(domain, value);
    }

    /** 供自检/健康检查用 */
    public static int domainCount() {
        return DICT.size();
    }

    /** 小工具：dict("A","甲","B","乙") */
    private static Map<String, String> dict(String... kv) {
        if (kv.length % 2 != 0) {
            throw new IllegalArgumentException("dict 参数必须成对");
        }
        Map<String, String> m = new LinkedHashMap<String, String>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put(kv[i], kv[i + 1]);
        }
        return Collections.unmodifiableMap(m);
    }
}
