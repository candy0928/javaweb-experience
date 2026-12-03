package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.WorkArea;

import java.util.List;

/**
 * 作业区业务接口（成员7）。
 *
 * <p>给成员8 预留的三个方法（他建任务时挑区域用），第一轮先实现前两个，
 * {@code contains} 等第二轮做分区校验时再补：</p>
 * <pre>
 *   List&lt;WorkArea&gt; listByOrg(Long orgId);           // 按单位查区域/分区
 *   List&lt;WorkArea&gt; listZones(Long parentId);         // 查某区域的直接分区
 *   boolean contains(Long areaId, double lng, double lat); // 点是否落在区域内
 * </pre>
 */
public interface AreaService {

    /** 区域列表（分页） */
    PageResult<WorkArea> page(PageQuery query);

    /** 全部区域/分区（地图页一次性取，数据量小，不做分页） */
    List<WorkArea> listAll();

    /** 下拉框：可选项目 */
    List<WorkArea> projectOptions();

    /**
     * 新建区域：校验 → 生成编码 → 算面积 → 落库 → 写版本记录。
     *
     * @param form       地图页面提交的表单
     * @param operatorId 当前登录用户 id，写成 create_by
     * @return 落库后的实体（含 id、areaCode、areaSize）
     */
    WorkArea create(WorkArea form, Long operatorId);

    /** 按 id 查一条（编辑页回显用）；不存在或已删抛 404 */
    WorkArea detail(Long id);

    /**
     * 编辑作业区：改名称 / 边界 / 归属 → 版本号 +1 → 再写一条版本记录。
     *
     * <p>不允许改：编码、节点类型、父级、创建人、状态。改状态走 {@link #changeStatus}。</p>
     *
     * @param form       页面提交的表单，必须带 id
     * @param operatorId 当前登录用户，写成 update_by / 版本记录的 create_by
     */
    WorkArea update(WorkArea form, Long operatorId);

    /**
     * 删除作业区（逻辑删）。
     *
     * <p>按《批量删除规范》登记表：{@code work_area} 不允许物理删；
     * 有分区或有野外任务引用时不给删，提示改「停用」。所以这里两种异常要能区分：
     * 参数/状态错误 422、与现存数据冲突 409。</p>
     */
    void remove(Long id, Long operatorId);

    /** 启用 / 停用（删除被拒时的替代动作），会写 biz_history */
    WorkArea changeStatus(Long id, String status, Long operatorId);
}
