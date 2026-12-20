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
 /** 只解析结果所属任务；授权仍由成员2正式服务完成。 */
 Map<String,Object> identificationEvidence(@Param("resultId") Long resultId,
                                            @Param("ownerId") Long ownerId,
                                            @Param("fileId") Long fileId);
 Long identificationTask(@Param("resultId") Long resultId,@Param("actor") Long actor);
 int speciesTable();
 int species(@Param("id") Long id);
 List<Map<String,Object>> speciesOptions();
 List<Map<String,Object>> workers(@Param("org") Long org);
 /** 新建草稿下拉：项目/区域/样点，按单位权限过滤；all=true 表示超管全量。 */
 List<Map<String,Object>> projectOptions(@Param("user") Long user,@Param("all") boolean all);
 List<Map<String,Object>> areaOptions(@Param("project") Long project,
                                      @Param("user") Long user,
                                      @Param("all") boolean all);
 List<Map<String,Object>> siteOptions(@Param("user") Long user,@Param("all") boolean all);
}
