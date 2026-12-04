package com.bjfu.senzhi.mapper.identify;
import com.bjfu.senzhi.entity.identify.FileInfo;
import org.apache.ibatis.annotations.Param;
public interface RelatedFileReadMapper {
 java.util.List<com.bjfu.senzhi.dto.identify.RelatedFileView> listRelated(@Param("type")String type,@Param("biz")Long biz);
 FileInfo findRelated(@Param("type")String type,@Param("biz")Long biz,@Param("file")Long file);
}
