package com.bjfu.senzhi.mapper.identify;

import com.bjfu.senzhi.entity.identify.FileInfo;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface IdentifyFileMapper {
    int insert(FileInfo file);
    long countOwned(@Param("ownerId") Long ownerId);
    List<FileInfo> pageOwned(@Param("ownerId") Long ownerId, @Param("offset") int offset, @Param("limit") int limit);
    FileInfo findOwned(@Param("id") Long id, @Param("ownerId") Long ownerId);
}
