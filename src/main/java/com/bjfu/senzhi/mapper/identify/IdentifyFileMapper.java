package com.bjfu.senzhi.mapper.identify;

import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.entity.identify.FileRelation;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface IdentifyFileMapper {
    int insert(FileInfo file);
    long countOwned(@Param("ownerId") Long ownerId);
    List<FileInfo> pageOwned(@Param("ownerId") Long ownerId, @Param("offset") int offset, @Param("limit") int limit);
    FileInfo findOwned(@Param("id") Long id, @Param("ownerId") Long ownerId);
    /** 仅按编号取文件（调用方已完成业务授权，禁止直接对外暴露）。 */
    FileInfo findAny(@Param("id") Long id);
    FileInfo lockOwnedFile(@Param("fileId") Long fileId, @Param("ownerId") Long ownerId);
    FileRelation findRelationForUpdate(@Param("fileId") Long fileId,@Param("bizType") String bizType,@Param("bizId") Long bizId);
    int upsertRelation(FileRelation relation);
    int deleteRelationLogically(@Param("fileId") Long fileId,@Param("bizType") String bizType,@Param("bizId") Long bizId,@Param("ownerId") Long ownerId);
    List<FileInfo> listOwnedByBiz(@Param("bizType") String bizType,@Param("bizId") Long bizId,@Param("ownerId") Long ownerId);
}
