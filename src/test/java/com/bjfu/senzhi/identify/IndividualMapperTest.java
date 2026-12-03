package com.bjfu.senzhi.identify;
import org.junit.Test;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.mapping.*;
import java.util.*;
import java.io.InputStream;
import static org.junit.Assert.*;
/** 真实MyBatis解析与BoundSql检查，不代表执行过MySQL SQL。 */
public class IndividualMapperTest {
 @Test public void parsesAndFiltersEveryReadAndUpdateByMembershipAndDeletion()throws Exception {
  Configuration config=new Configuration();String path="mybatis/mapper/IndividualMapper.xml";
  try(InputStream in=getClass().getClassLoader().getResourceAsStream(path)){assertNotNull(in);new XMLMapperBuilder(in,config,path,config.getSqlFragments()).parse();}
  String ns="com.bjfu.senzhi.mapper.identify.IndividualMapper.";Map<String,Object> p=new HashMap<>();p.put("id",1L);p.put("actor",7L);p.put("species",6L);p.put("offset",0);p.put("limit",10);p.put("row",new com.bjfu.senzhi.entity.identify.Individual());
  for(String id:new String[]{"findAccessible","lockAccessible","countBySpecies","listBySpecies","updateBasic"}){
   BoundSql b=config.getMappedStatement(ns+id).getBoundSql(p);String sql=b.getSql().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);
   assertTrue(id,sql.contains("i.deleted=0"));assertTrue(id,sql.contains("m.user_id=?"));assertTrue(id,sql.contains("m.deleted=0"));assertTrue(id,sql.contains("m.status='active'"));assertTrue(id,sql.contains("o.status='active'"));assertTrue(id,sql.contains("u.status='enabled'"));assertFalse(id,sql.contains("join species"));
   assertTrue(b.getParameterMappings().stream().anyMatch(m->m.getProperty().equals("actor")));
  }
  String update=config.getMappedStatement(ns+"updateBasic").getBoundSql(p).getSql().toLowerCase(Locale.ROOT);assertFalse(update.contains("i.create_by=?"));assertTrue(update.contains("update_by=?"));assertTrue(update.contains("update_time=current_timestamp"));String assignments=update.substring(update.indexOf(" set ")+5,update.indexOf("where"));assertFalse(assignments.contains("species_id="));assertFalse(assignments.contains("org_id="));assertFalse(assignments.contains("individual_code="));assertFalse(assignments.contains("create_by="));assertFalse(assignments.contains("create_time="));
  BoundSql boundUpdate=config.getMappedStatement(ns+"updateBasic").getBoundSql(p);assertFalse(boundUpdate.getParameterMappings().stream().anyMatch(m->Arrays.asList("row.orgId","row.createBy","row.updateBy","row.updateTime").contains(m.getProperty())));
  assertTrue(config.getMappedStatement(ns+"lockAccessible").getBoundSql(p).getSql().contains("FOR UPDATE"));
  MappedStatement insert=config.getMappedStatement(ns+"insert");assertTrue(insert.getKeyGenerator() instanceof org.apache.ibatis.executor.keygen.Jdbc3KeyGenerator);assertArrayEquals(new String[]{"id"},insert.getKeyProperties());
  String sql=insert.getBoundSql(new com.bjfu.senzhi.entity.identify.Individual()).getSql();assertFalse(sql.contains("create_time"));assertFalse(sql.contains("observation"));
 }
}
