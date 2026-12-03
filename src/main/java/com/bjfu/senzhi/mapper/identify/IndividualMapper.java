package com.bjfu.senzhi.mapper.identify;
import com.bjfu.senzhi.entity.identify.Individual;
import org.apache.ibatis.annotations.Param;
import java.util.List;
/** 外部单位/作业区仅只读验证，不JOIN物种表。 */
public interface IndividualMapper {
 int organizationExists(@Param("org") Long org);
 int member(@Param("org") Long org, @Param("actor") Long actor);
 int areaExists(@Param("area") Long area, @Param("org") Long org);
 int insert(Individual row);
 Individual findAccessible(@Param("id") Long id, @Param("actor") Long actor);
 Individual lockAccessible(@Param("id") Long id, @Param("actor") Long actor);
 long countBySpecies(@Param("species") Long species, @Param("actor") Long actor);
 List<Individual> listBySpecies(@Param("species") Long species,@Param("actor") Long actor,@Param("offset") int offset,@Param("limit") int limit);
 int updateBasic(@Param("row") Individual row,@Param("actor") Long actor);
}
