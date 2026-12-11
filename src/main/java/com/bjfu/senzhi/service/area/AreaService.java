package com.bjfu.senzhi.service.area;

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

    /**
     * 区域列表（分页）。
     *
     * @param orgId 数据范围，null=全量（超管）、非空=只看该单位；由 Controller 从
     *              {@code DataScopeService.readScope} 取，服务层不再判断角色
     */
    PageResult<WorkArea> page(PageQuery query, Long orgId);

    /**
     * 带筛选的分页：{@code keyword} 匹配名称/编码，{@code status} 精确匹配（ACTIVE/DISABLED）。
     *
     * <p>两个参数都为空时与 {@link #page(PageQuery, Long)} 等价。</p>
     */
    PageResult<WorkArea> page(PageQuery query, Long orgId, String keyword, String status);

    /** 全部区域/分区（地图页一次性取，数据量小，不做分页） */
    List<WorkArea> listAll();

    /** 下拉框：可选项目，orgId 非空时只列本单位项目 */
    List<WorkArea> projectOptions(Long orgId);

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

    /**
     * 某个区域下的直接分区（按 id 正序）。
     *
     * <p>成员8 建野外任务时挑分区用的下拉数据源；parentId 为空返回空列表而不是报错，
     * 页面首屏还没选区域时不该弹出红字。</p>
     */
    List<WorkArea> listZones(Long parentId);

    /**
     * 新建分区：分区必须挂在「区域」下，且边界要完全落在父区边界内。
     *
     * <p>校验顺序（有意安排）：</p>
     * <ol>
     *   <li>父区存在、是 AREA、未停用、有边界坐标——父区本身不可用就没必要往下走</li>
     *   <li>归属必须与父区一致（单位 / 项目），不允许把分区挂到别的项目下</li>
     *   <li>名称 / 边界 / 面积，与新建区域共用同一套 {@code validateAndMeasure}</li>
     *   <li>{@code ST_Contains} 空间包含校验——<b>服务端兜底，不能只靠前端地图提示</b></li>
     *   <li>编码自动生成 {@code 父区编码-Z序号}，如 WA-001-Z3</li>
     * </ol>
     *
     * @param form       页面提交的表单，必须带 parentId
     * @param operatorId 当前登录用户，写成 create_by
     * @return 落库后的分区实体（含 id、areaCode、areaSize）
     */
    WorkArea createZone(WorkArea form, Long operatorId);
}
