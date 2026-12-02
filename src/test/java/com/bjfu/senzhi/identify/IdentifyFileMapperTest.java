package com.bjfu.senzhi.identify;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import com.bjfu.senzhi.entity.identify.FileInfo;
import org.junit.Test;
import java.io.InputStream;
import java.util.*;
import static org.junit.Assert.*;

/** 真实MyBatis映射解析与参数绑定检查，不建立数据库连接。 */
public class IdentifyFileMapperTest {
    @Test public void mapperParsesAndEveryReadBindsOwnerAndDeletionFilter()throws Exception {
        Configuration config=new Configuration();String path="mybatis/mapper/IdentifyFileMapper.xml";
        try(InputStream in=getClass().getClassLoader().getResourceAsStream(path)){assertNotNull(in);new XMLMapperBuilder(in,config,path,config.getSqlFragments()).parse();}
        String ns="com.bjfu.senzhi.mapper.identify.IdentifyFileMapper.";
        Map<String,Object> params=new HashMap<>();params.put("ownerId",7L);params.put("id",1L);params.put("offset",0);params.put("limit",10);
        for(String id:new String[]{"findOwned","pageOwned","countOwned"}){
            org.apache.ibatis.mapping.BoundSql bound=config.getMappedStatement(ns+id).getBoundSql(params);
            String sql=bound.getSql().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);
            assertTrue(sql.contains("uploader_id=?"));assertTrue(sql.contains("deleted=0"));
            assertTrue(bound.getParameterMappings().stream().anyMatch(p->p.getProperty().equals("ownerId")));
        }
        assertTrue(config.getMappedStatement(ns+"insert").getKeyGenerator() instanceof org.apache.ibatis.executor.keygen.Jdbc3KeyGenerator);
        assertArrayEquals(new String[]{"id"},config.getMappedStatement(ns+"insert").getKeyProperties());
        assertTrue(config.getMappedStatement(ns+"insert").getBoundSql(new FileInfo()).getParameterMappings().stream().anyMatch(p->p.getProperty().equals("mediaType")));
        assertFalse(config.getMappedStatement(ns+"insert").getBoundSql(new FileInfo()).getSql().contains("create_time"));
    }
}
