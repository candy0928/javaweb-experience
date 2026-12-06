package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.entity.SpeciesSuggestion;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface SpeciesSuggestionMapper {
    int insert(SpeciesSuggestion row);
    long countMine(@Param("expertId") Long expertId, @Param("status") String status);
    List<SpeciesSuggestion> listMine(@Param("expertId") Long expertId, @Param("status") String status,
                                     @Param("offset") int offset, @Param("limit") int limit);
    long countAll(@Param("status") String status);
    List<SpeciesSuggestion> listAll(@Param("status") String status, @Param("offset") int offset, @Param("limit") int limit);
    SpeciesSuggestion find(@Param("id") Long id);
    int review(@Param("id") Long id, @Param("status") String status, @Param("reviewerId") Long reviewerId,
               @Param("reviewNote") String reviewNote);
    int updateSpeciesField(@Param("speciesId") Long speciesId, @Param("column") String column,
                           @Param("value") String value);
    List<Map<String, Object>> speciesOptions();
    Long idByName(@Param("name") String name);
}
