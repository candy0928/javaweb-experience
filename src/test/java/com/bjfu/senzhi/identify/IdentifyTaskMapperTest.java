package com.bjfu.senzhi.identify;
import org.junit.Test;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.mapping.BoundSql;
import java.io.InputStream;
import java.util.*;
import static org.junit.Assert.*;
public class IdentifyTaskMapperTest {
    @Test public void allQueriesScopeOwnerAndDeletedAndNoSpeciesJoin() throws Exception {
        Configuration c=new Configuration();String path="mybatis/mapper/IdentifyTaskMapper.xml";
        try(InputStream in=getClass().getClassLoader().getResourceAsStream(path)){new XMLMapperBuilder(in,c,path,c.getSqlFragments()).parse();}
        Map<String,Object> p=new HashMap<>();p.put("id",1L);p.put("ownerId",7L);p.put("offset",0);p.put("limit",10);
        String ns="com.bjfu.senzhi.mapper.identify.IdentifyTaskMapper.";
        for(String name:Arrays.asList("findOwned","lockOwned","countOwned","pageOwned","resultsOwned","start","succeed","fail")){
            BoundSql b=c.getMappedStatement(ns+name).getBoundSql(p);String sql=b.getSql().toLowerCase(Locale.ROOT);
            assertTrue(name,sql.contains("submitter_id"));assertTrue(name,sql.contains("deleted=0"));assertFalse(sql.contains("join species"));
            assertTrue(b.getParameterMappings().stream().anyMatch(m->"ownerId".equals(m.getProperty())));
        }
        assertTrue(c.getMappedStatement(ns+"lockOwned").getBoundSql(p).getSql().contains("FOR UPDATE"));
        for(String name:Arrays.asList("insertTask","insertResult"))assertTrue(c.getMappedStatement(ns+name).getKeyGenerator() instanceof org.apache.ibatis.executor.keygen.Jdbc3KeyGenerator);
    }
}
