package com.bjfu.senzhi.mapper.identify;
import com.bjfu.senzhi.entity.identify.Individual;
import org.apache.ibatis.annotations.Param;
import java.util.List;
/** 观察专用读取，不扩张个体维护权限。 */
public interface ObservationSelectionMapper {
 Individual lock(@Param("id") Long id);
 long count(@Param("species") Long species,@Param("org") Long org,@Param("actor") Long actor);
 List<Individual> page(@Param("species") Long species,@Param("org") Long org,@Param("actor") Long actor,@Param("offset") int offset,@Param("limit") int limit);
}
