package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.dto.NotifyRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 站内通知 SQL（owner：成员1） */
public interface NotifyMapper {

    /** 幂等插入：唯一键冲突时不插入，返回 0 */
    int insertIgnore(@Param("receiverId") Long receiverId,
                     @Param("bizType") String bizType,
                     @Param("bizId") Long bizId,
                     @Param("dedupeKey") String dedupeKey,
                     @Param("title") String title,
                     @Param("content") String content);

    NotifyRow selectMine(@Param("receiverId") Long receiverId, @Param("id") Long id);

    List<NotifyRow> selectPage(@Param("receiverId") Long receiverId,
                               @Param("readFlag") String readFlag,
                               @Param("offset") int offset,
                               @Param("limit") int limit);

    int count(@Param("receiverId") Long receiverId,
              @Param("readFlag") String readFlag);

    int countUnread(@Param("receiverId") Long receiverId);

    int markRead(@Param("receiverId") Long receiverId,
                 @Param("ids") List<Long> ids);

    /** 批量软删除（只能删自己的、未删除的） */
    int softDeleteBatch(@Param("receiverId") Long receiverId,
                        @Param("ids") List<Long> ids);

    /** 批量标记已读（只能改自己的） */
    int markReadBatch(@Param("receiverId") Long receiverId,
                      @Param("ids") List<Long> ids);
}
