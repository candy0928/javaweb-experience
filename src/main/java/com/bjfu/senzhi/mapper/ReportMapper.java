package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.entity.ReportRecord;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ReportMapper {
    Long findPending(@Param("postId") Long postId, @Param("reporterId") Long reporterId);
    int insert(@Param("report") ReportRecord report);
    ReportRecord get(@Param("id") Long id);
    ReportRecord lock(@Param("id") Long id);
    long count(@Param("status") String status, @Param("keyword") String keyword);
    List<ReportRecord> page(@Param("status") String status, @Param("keyword") String keyword, @Param("offset") long offset,
                            @Param("limit") int limit);
    int finish(@Param("id") Long id, @Param("handlerId") Long handlerId,
               @Param("status") String status, @Param("opinion") String opinion);
}
