package com.bjfu.senzhi.mapper.identify;

import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface GalleryMapper {
    List<String> communityTables();
    List<Long> usedImages(@Param("ids") List<Long> ids, @Param("posts") boolean posts,
                          @Param("revisions") boolean revisions);
    int rename(@Param("owner") Long owner, @Param("id") Long id, @Param("name") String name);
    int remove(@Param("owner") Long owner, @Param("ids") List<Long> ids);
}
