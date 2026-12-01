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

    /** 写一条边界版本记录（只增不改，留痕） */
    int insertVersion(WorkArea area);
}
