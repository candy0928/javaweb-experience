package com.bjfu.senzhi.mapper.identify;
import com.bjfu.senzhi.entity.identify.*;
import org.apache.ibatis.annotations.Param;
import java.util.List;
public interface IdentifyTaskMapper {
    int insertTask(IdentifyTask task);
    IdentifyTask findOwned(@Param("id") Long id, @Param("ownerId") Long ownerId);
    IdentifyTask lockOwned(@Param("id") Long id, @Param("ownerId") Long ownerId);
    long countOwned(@Param("ownerId") Long ownerId);
    List<IdentifyTask> pageOwned(@Param("ownerId") Long ownerId,@Param("offset") int offset,@Param("limit") int limit);
    List<IdentifyResult> resultsOwned(@Param("id") Long id,@Param("ownerId") Long ownerId);
    int start(@Param("id") Long id,@Param("ownerId") Long ownerId);
    int succeed(@Param("id") Long id,@Param("ownerId") Long ownerId);
    int fail(@Param("id") Long id,@Param("ownerId") Long ownerId);
    int insertResult(IdentifyResult result);
}
