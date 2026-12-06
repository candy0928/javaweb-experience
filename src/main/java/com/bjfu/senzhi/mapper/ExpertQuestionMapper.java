package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.entity.ExpertQuestion;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.entity.ExpertReply;
import com.bjfu.senzhi.entity.ExpertQuestionSupplement;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/** 仅写成员5问题表；审核/分派轮次只读公共历史，写入始终通过公共Service。 */
public interface ExpertQuestionMapper {
    Long lockUser(@Param("id") Long id);
    Long lockExpert(@Param("id") Long id);
    int approved(@Param("id") Long id);
    List<SysUser> candidates();
    List<java.util.Map<String, Object>> candidatesWithDirection();
    int setPublic(@Param("id") Long id, @Param("isPublic") int isPublic);
    int insert(ExpertQuestion question);
    ExpertQuestion find(@Param("id") Long id);
    ExpertQuestion lock(@Param("id") Long id);
    int count(@Param("actor") Long actor,@Param("scope") String scope,@Param("status") String status,@Param("kind") String kind);
    List<ExpertQuestion> page(@Param("actor") Long actor,@Param("scope") String scope,@Param("status") String status,@Param("kind") String kind,@Param("offset") int offset,@Param("limit") int limit);
    int transition(@Param("id") Long id,@Param("oldStatus") String oldStatus,@Param("status") String status,@Param("expertId") Long expertId);
    int rounds(@Param("id") Long id,@Param("oldStatus") String oldStatus,@Param("newStatus") String newStatus);
    long historyVersion(@Param("id") Long id);
    int insertReply(ExpertReply reply);
    int insertSupplement(ExpertQuestionSupplement supplement);
    List<ExpertReply> replies(@Param("id") Long id);
    List<ExpertQuestionSupplement> supplements(@Param("id") Long id);
}
