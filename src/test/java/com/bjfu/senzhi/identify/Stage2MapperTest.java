package com.bjfu.senzhi.identify;
import org.junit.Test;import static org.junit.Assert.*;import org.apache.ibatis.session.Configuration;import org.apache.ibatis.builder.xml.XMLMapperBuilder;import java.io.*;import java.util.*;
public class Stage2MapperTest {
 @Test public void realMyBatisBindsRelationshipAndCurrentReadQueries()throws Exception{Configuration c=new Configuration();for(String name:new String[]{"RelatedFileReadMapper","ObservationIndividualMapper"}){String p="mybatis/mapper/"+name+".xml";try(InputStream in=getClass().getClassLoader().getResourceAsStream(p)){new XMLMapperBuilder(in,c,p,c.getSqlFragments()).parse();}}
 Map<String,Object> args=new HashMap<>();args.put("type","QUESTION");args.put("biz",1L);args.put("file",2L);args.put("org",3L);
 String related=c.getMappedStatement("com.bjfu.senzhi.mapper.identify.RelatedFileReadMapper.findRelated").getBoundSql(args).getSql();assertTrue(related.contains("r.deleted=0"));assertTrue(related.contains("f.deleted=0"));assertTrue(related.contains("r.file_id=?"));assertFalse(related.contains("expert_question"));
 String codes=c.getMappedStatement("com.bjfu.senzhi.mapper.identify.ObservationIndividualMapper.lockCodes").getBoundSql(args).getSql();assertTrue(codes.contains("FOR UPDATE"));assertFalse(codes.contains("deleted=0"));
 }
}
