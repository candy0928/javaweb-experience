package com.bjfu.senzhi.mapper.identify;

import org.apache.ibatis.annotations.Param;

public interface AudioListMapper {
    int removeTask(@Param("owner") Long owner, @Param("id") Long id);
    int removeFile(@Param("owner") Long owner, @Param("id") Long id);
}
