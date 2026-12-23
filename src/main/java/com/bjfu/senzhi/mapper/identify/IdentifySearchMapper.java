package com.bjfu.senzhi.mapper.identify;
import org.apache.ibatis.annotations.Param;import java.util.*;import com.bjfu.senzhi.entity.identify.*;
public interface IdentifySearchMapper {
 long tasks(@Param("actor")Long a,@Param("keyword")String k,@Param("mediaType")String mediaType);List<IdentifyTask> taskPage(@Param("actor")Long a,@Param("keyword")String k,@Param("mediaType")String mediaType,@Param("offset")int o,@Param("limit")int l);
 long files(@Param("actor")Long a,@Param("keyword")String k,@Param("mediaType")String mediaType,@Param("fileType")String fileType,@Param("allOwners")boolean allOwners);
List<FileInfo> filePage(@Param("actor")Long a,@Param("keyword")String k,@Param("mediaType")String mediaType,@Param("fileType")String fileType,@Param("allOwners")boolean allOwners,@Param("sort")String sort,@Param("offset")int o,@Param("limit")int l);
}