package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.entity.identify.FileRelation;
import org.junit.Test;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import java.io.InputStream;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;
public class FileRelationMapperTest {
    @Test public void ownerDeletedAndCurrentReadSqlAreBoundAndSafe()throws Exception {
        Configuration c=new Configuration();String path="mybatis/mapper/IdentifyFileMapper.xml";
        try(InputStream in=getClass().getClassLoader().getResourceAsStream(path)){new XMLMapperBuilder(in,c,path,c.getSqlFragments()).parse();}
        String ns="com.bjfu.senzhi.mapper.identify.IdentifyFileMapper.";Map<String,Object> p=new HashMap<>();p.put("fileId",1L);p.put("ownerId",7L);p.put("id",4L);p.put("bizType","OBSERVATION");p.put("bizId",99L);
        for(String name:Arrays.asList("lockOwnedFile","deleteRelationLogically","listOwnedByBiz")){
            org.apache.ibatis.mapping.BoundSql b=c.getMappedStatement(ns+name).getBoundSql(p);String sql=b.getSql();assertTrue(sql,sql.contains("uploader_id="));assertTrue(sql,sql.contains("deleted=0"));assertTrue(b.getParameterMappings().stream().anyMatch(m->"ownerId".equals(m.getProperty())));assertFalse(sql.toUpperCase(Locale.ROOT).contains("DELETE FROM"));
        }
        for(String name:Arrays.asList("lockOwnedFile","findRelationForUpdate"))assertTrue(c.getMappedStatement(ns+name).getBoundSql(p).getSql().contains("FOR UPDATE"));
        String list=c.getMappedStatement(ns+"listOwnedByBiz").getBoundSql(p).getSql();assertTrue(list.contains("r.deleted=0"));assertTrue(list.contains("f.deleted=0"));assertTrue(list.contains("r.biz_type="));assertTrue(list.contains("r.biz_id="));
        String upsert=c.getMappedStatement(ns+"upsertRelation").getBoundSql(new FileRelation()).getSql();
        assertTrue(upsert.contains("ON DUPLICATE KEY UPDATE"));assertTrue(upsert.contains("update_by=IF(deleted=1,"));assertTrue(upsert.contains("deleted=IF(deleted=1,0,deleted)"));
        String duplicatePart=upsert.substring(upsert.indexOf("ON DUPLICATE KEY UPDATE"));assertFalse(duplicatePart.contains("create_by="));assertFalse(duplicatePart.contains("create_time="));assertFalse(duplicatePart.matches("(?s).*\\bid\\s*=.*"));
        assertFalse(upsert.contains("create_time"));

    }
    @Test public void existingDdlProvidesThreeColumnUniqueIndex()throws Exception {
        String ddl=new String(Files.readAllBytes(Paths.get("sql/pending/M2-identify.sql")),java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(ddl.contains("UNIQUE KEY uk_m2_file_biz (file_id, biz_type, biz_id)"));
    }
}
