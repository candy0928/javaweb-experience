package com.bjfu.senzhi.mapper.identify;
import com.bjfu.senzhi.dto.identify.PendingVerification;
import com.bjfu.senzhi.entity.identify.*;
import org.apache.ibatis.annotations.Param;
import java.util.List;
public interface VerificationMapper {
    long countPending();
    List<PendingVerification> pagePending(@Param("offset") int offset,@Param("limit") int limit);
    IdentifyResult lockSuccessfulResult(@Param("resultId") Long resultId);
    Long lockActiveVerification(@Param("resultId") Long resultId);
    int insert(Verification verification);
}
