package com.bjfu.senzhi.mapper;
import java.util.*;
import org.apache.ibatis.annotations.Param;
/** M8只读跨模块适配；所有外部表由原owner维护。 */
public interface FieldReferenceMapper {
 Map<String,Object> area(@Param("id") Long id,@Param("project") Long project);
 int site(@Param("id") Long id,@Param("area") Long area);
 List<Long> organizations(@Param("user") Long user);
 List<Long> areas(@Param("user") Long user);
 int member(@Param("user") Long user,@Param("org") Long org,@Param("area") Long area);
 List<Map<String,Object>> observationFiles(@Param("id") Long id);
 int speciesTable();
 int species(@Param("id") Long id);
 List<Map<String,Object>> speciesOptions();
 List<Map<String,Object>> workers(@Param("org") Long org);
}
