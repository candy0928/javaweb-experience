package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.entity.ApiConfig;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 外部接口配置（owner：成员1）。密钥只在后端使用，任何页面/接口都不回传明文。 */
public interface ApiConfigMapper {

    List<ApiConfig> selectPage(@Param("keyword") String keyword,
                               @Param("status") String status,
                               @Param("offset") int offset,
                               @Param("limit") int limit);

    int countAll(@Param("keyword") String keyword, @Param("status") String status);

    ApiConfig selectById(@Param("id") Long id);

    ApiConfig selectByCode(@Param("apiCode") String apiCode);

    int insert(ApiConfig config);

    int update(ApiConfig config);

    int updateStatus(@Param("id") Long id, @Param("status") String status);

    int logicalDelete(@Param("id") Long id);
}
