package com.bjfu.senzhi.mapper.identify;
import org.apache.ibatis.annotations.Param;
import java.util.List;
public interface ObservationIndividualMapper {
 String lockOrganizationCode(@Param("org") Long org);
 List<String> lockCodes(@Param("org") Long org);
}
