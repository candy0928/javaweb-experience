package com.bjfu.senzhi.mapper;
import com.bjfu.senzhi.entity.ExpertProfile;
import com.bjfu.senzhi.dto.ExpertProfileRow;
import org.apache.ibatis.annotations.Param;
import java.util.List;
/** 只写expert_profile；读取sys_user及审核历史，角色/通知/历史全部由公共Service写。 */
public interface ExpertProfileMapper {
    Long lockActiveUser(@Param("userId") Long userId);
    ExpertProfile findMine(@Param("userId") Long userId);
    ExpertProfile findActive(@Param("id") Long id);
    ExpertProfile lockProfile(@Param("id") Long id);
    int insert(ExpertProfile profile);
    int resubmit(@Param("id") Long id,@Param("direction") String direction,@Param("intro") String intro);
    int count(@Param("status") String status);
    List<ExpertProfileRow> page(@Param("status") String status,@Param("offset") int offset,@Param("limit") int limit);
    int audit(@Param("id") Long id,@Param("status") String status,@Param("operatorId") Long operatorId,@Param("opinion") String opinion);
    /** 只读审核历史；须在持有档案锁的审核事务内、写入本次历史后调用。 */
    int countAuditRounds(@Param("id") Long id);
}
