package com.bjfu.senzhi.identify;
import org.junit.Test;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import com.bjfu.senzhi.entity.identify.Verification;
import java.io.InputStream;
import java.util.*;
import static org.junit.Assert.*;
public class VerificationMapperTest {
    @Test public void sqlUsesResultLevelPendingFilterAndCurrentReadLocks() throws Exception {
        Configuration c=new Configuration();String path="mybatis/mapper/VerificationMapper.xml";
        try(InputStream in=getClass().getClassLoader().getResourceAsStream(path)){new XMLMapperBuilder(in,c,path,c.getSqlFragments()).parse();}
        String ns="com.bjfu.senzhi.mapper.identify.VerificationMapper.";Map<String,Object> p=new HashMap<>();p.put("resultId",101L);p.put("offset",0);p.put("limit",10);
        for(String name:Arrays.asList("countPending","pagePending")){
            String sql=c.getMappedStatement(ns+name).getBoundSql(p).getSql().replaceAll("\\s+"," ");
            for(String expected:Arrays.asList("t.status='SUCCESS'","r.deleted=0","t.deleted=0","NOT EXISTS","v.object_type='IDENTIFY_RESULT'","v.object_id=r.id","v.deleted=0"))assertTrue(sql,sql.contains(expected));
            assertFalse(sql.contains("species "));assertFalse(sql.contains("submitter_id="));
        }
        for(String name:Arrays.asList("lockSuccessfulResult","lockActiveVerification"))assertTrue(c.getMappedStatement(ns+name).getBoundSql(p).getSql().contains("FOR UPDATE"));
        String insert=c.getMappedStatement(ns+"insert").getBoundSql(new Verification()).getSql();assertFalse(insert.contains("verify_time"));assertFalse(insert.contains("create_time"));assertTrue(insert.contains("before_snapshot"));
        assertTrue(c.getMappedStatement(ns+"insert").getKeyGenerator() instanceof org.apache.ibatis.executor.keygen.Jdbc3KeyGenerator);
    }
}
