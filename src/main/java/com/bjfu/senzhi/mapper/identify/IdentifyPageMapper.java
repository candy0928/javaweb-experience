package com.bjfu.senzhi.mapper.identify;
import org.apache.ibatis.annotations.Param;
import java.util.*;
/** 仅查询成员2复核数据；任务归属在SQL中再次保护。 */
public interface IdentifyPageMapper {
 Map<String,Object> deletionStateOwned(@Param("task")Long task,@Param("actor")Long actor);
 List<Map<String,Object>> reviewsOwned(@Param("task")Long task,@Param("actor")Long actor);
}
