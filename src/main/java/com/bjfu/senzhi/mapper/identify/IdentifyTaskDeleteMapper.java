package com.bjfu.senzhi.mapper.identify;
import org.apache.ibatis.annotations.Param;
/** 仅成员2识别任务逻辑删除，不删除文件、结果或其他模块记录。 */
public interface IdentifyTaskDeleteMapper {
 int deleteEmptyOwned(@Param("id")Long id,@Param("actor")Long actor);
}
