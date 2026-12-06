package com.bjfu.senzhi.service.identify;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.identify.FileView;
import com.bjfu.senzhi.entity.identify.FileInfo;
import java.io.*;

/**
 * 跨模块文件入口。actorId仅用于兼容和身份一致性校验，不授予调用方切换用户的能力。
 * 文件操作要求CurrentUser登录态；调用方必须传当前用户ID，未登录401、不一致403。
 * 内部调用必须经Spring代理并保留认证请求上下文；不支持无认证的后台代操作。
 * 输入/输出流由调用方关闭，FileInfo为内部元数据，不直接序列化到前端。
 */
public interface IdentifyFileService {
    FileView upload(Long actorId, String filename, String contentType, InputStream content, long declaredSize) throws IOException;
    PageResult<FileView> pageMine(Long actorId, PageQuery query);
    FileInfo metadataMine(Long actorId, Long id);
    InputStream openMine(Long actorId, Long id) throws IOException;
    /** 按文件归属者读取（调用方已完成业务授权）：不依赖当前登录态，供公开帖图片等场景使用。 */
    FileInfo metadataOfOwner(Long ownerId, Long id);
    InputStream openOfOwner(Long ownerId, Long id) throws IOException;
    /** 仅按编号读取（调用方已完成业务授权）。 */
    FileInfo metadataAny(Long id);
    InputStream openAny(Long id) throws IOException;
    long maxImageBytes();
    /** 调用方先完成业务对象授权。本方法只检查登录、operatorId一致及文件本人归属。返回原关联ID，重复/恢复均幂等。独立事务死锁最多尝试3次，已有外层事务不做局部重试。 */
    Long bind(Long fileId, String bizType, Long bizId, Long operatorId);
    /** 仅逻辑解绑；不存在或已解绑的关联不产生副作用，但文件仍须属于本人且有效。同事务新文件锁按fileId升序，否则409并回滚。 */
    void unbind(Long fileId, String bizType, Long bizId, Long operatorId);
    /** 调用方负责业务对象授权；无论对象是否公开，本入口只返回当前登录用户自己的有效文件。 */
    java.util.List<FileView> listByBiz(String bizType, Long bizId);
}
