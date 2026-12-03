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

    /** 分页查询作业区（区域在前，同层按 id 倒序，最新建的排最上面） */
    List<WorkArea> selectPage(@Param("offset") int offset, @Param("limit") int limit);

    /** 作业区总数（分页用） */
    int countAll();

    /** 全部作业区（地图页一次性取，数据量小） */
    List<WorkArea> selectAll();

    /** 按主键查（保存后回显 / 后续编辑用） */
    WorkArea selectById(@Param("id") Long id);

    /** 当前最大 id，用于生成下一个区域编码 WA-xxx */
    Long selectMaxId();

    /** 下拉框：可选项目（id + 名称） */
    List<WorkArea> selectProjectOptions();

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

    /** 该区域下还有几个未删除的分区 */
    int countZones(@Param("parentId") Long parentId);

    /** 写一条边界版本记录（只增不改，留痕） */
    int insertVersion(WorkArea area);
}
