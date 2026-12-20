package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.entity.WorkArea;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 作业区 Mapper（成员7）。SQL 一律写在 {@code resources/mybatis/mapper/AreaMapper.xml}。
 *
 * <p>只碰自己模块的表：work_area / work_area_version / survey_project。
 * 不 join sys_org（那张表属成员1，还没建），避免 NoSuchTable 把整个页面拖死。</p>
 */
public interface AreaMapper {

    /**
     * 分页查询作业区（区域在前，同层按 id 倒序，最新建的排最上面）。
     *
     * @param orgId 数据范围：null=全量（超管），否则只查这个单位——由 {@code DataScopeService} 算出来，不信前端
     */
    List<WorkArea> selectPage(@Param("offset") int offset, @Param("limit") int limit,
                              @Param("orgId") Long orgId);

    /** 作业区总数（分页用），与 {@link #selectPage} 同一套 orgId 条件 */
    int countAll(@Param("orgId") Long orgId);

    /**
     * 带筛选的分页查询：keyword 匹配名称/编码，status 精确匹配；空值表示不过滤。
     *
     * <p>单独开一个方法而不是给 selectPage 加参数：地图总览页、分区下拉都在调 selectPage，
     * 加参数要改一堆调用点，还容易漏传。</p>
     */
    List<WorkArea> selectPageFiltered(@Param("offset") int offset, @Param("limit") int limit,
                                      @Param("orgId") Long orgId,
                                      @Param("keyword") String keyword,
                                      @Param("status") String status);

    /** 与 {@link #selectPageFiltered} 同一套条件的总数 */
    int countFiltered(@Param("orgId") Long orgId,
                      @Param("keyword") String keyword,
                      @Param("status") String status);

    /** 全部作业区（地图页一次性取，数据量小） */
    List<WorkArea> selectAll();

    /** 按主键查（保存后回显 / 后续编辑用） */
    WorkArea selectById(@Param("id") Long id);

    /** 当前最大 id，用于生成下一个区域编码 WA-xxx */
    Long selectMaxId();

    /** 下拉框：可选项目（id + 名称），orgId 非空时只列本单位的项目 */
    List<WorkArea> selectProjectOptions(@Param("orgId") Long orgId);

    /** 编码是否已被占用（建区域前自检，中文提示比数据库唯一键报错友好） */
    int countByCode(@Param("areaCode") String areaCode);

    /** 新增作业区，主键回填到 {@code area.id} */
    int insert(WorkArea area);

    /**
     * 修改作业区（第二轮：改名 / 改边界 / 改归属）。
     *
     * <p>编码、节点类型、父级<b>不在</b>这里改：编码是业务标识，层级变动属于"建分区"，
     * 要单独校验父子关系，混进一个 update 里迟早出错。</p>
     */
    int update(WorkArea area);

    /** 逻辑删（deleted=1）。物理删有历史关联的数据违反《批量删除规范》第 7 条 */
    int softDelete(@Param("id") Long id, @Param("operatorId") Long operatorId);

    /** 只改状态（启用 / 停用），删除被拒时的唯一出路 */
    int updateStatus(@Param("id") Long id, @Param("status") String status,
                     @Param("operatorId") Long operatorId);

    /**
     * 有多少野外任务引用了这个作业区（含已逻辑删的任务）。
     *
     * <p>已删的任务也照样算：它的 {@code work_area_id} 还在指向本行，
     * 真删掉区域，历史任务就断链了。</p>
     */
    int countFieldTasks(@Param("id") Long id);

    /**
     * 该作业区下的样点数量（未删）。
     *
     * <p>删区域前必须查这一项：《批量删除规范》里 {@code work_area} 是"有引用只能停用"，
     * 样点是区域的下游数据，删了区域会让样点的 {@code area_id} 悬空。</p>
     */
    int countSites(@Param("id") Long id);

    /** 该区域被几个项目引用（project_area 中间表，未删除的绑定） */
    int countProjectBindings(@Param("id") Long id);

    /** 该区域下还有几个未删除的分区 */
    int countZones(@Param("parentId") Long parentId);

    /** 某区域下的直接分区，按 id 正序（成员8 建任务的下拉数据源） */
    List<WorkArea> selectZones(@Param("parentId") Long parentId);

    /**
     * 某个父区下所有分区的编码（<b>含已逻辑删的分区</b>）。
     *
     * <p>为什么连已删的也算：{@code uk_area_code} 对逻辑删的行同样生效，
     * 只看未删的会生成一个已被占用的 {@code WA-001-Z2}，插入时撞唯一键。</p>
     */
    List<String> selectChildCodes(@Param("parentId") Long parentId);

    /**
     * 分区是否完全落在父区边界内。
     *
     * <p>交给 MySQL 的 {@code ST_Contains} 做，不用 Java 自己写点在多边形内：
     * 前后端各写一套几何算法，凹多边形、边界相切的情况迟早对不上。</p>
     *
     * @return 1 = 完全包含，0 = 有部分超出（或几何非法时被 IFNULL 兜成 0）
     */
    int countZoneInside(@Param("parentGeo") String parentGeo,
                        @Param("childGeo") String childGeo);

    /** 写一条边界版本记录（只增不改，留痕） */
    int insertVersion(WorkArea area);
}
