package com.bjfu.senzhi.mapper.identify;
import org.apache.ibatis.annotations.Param;import com.bjfu.senzhi.entity.identify.*;
public interface IdentifySpecialMapper {
 IdentifyTask lockOwned(@Param("id")Long id,@Param("actor")Long actor);
 int insert(IdentifyResult r);
 int finish(@Param("id")Long id,@Param("actor")Long actor,@Param("org")Long org);
 int resultCount(@Param("id")Long id);
}
