package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.service.identify.IdentifyTaskDeletionService;
import com.bjfu.senzhi.mapper.identify.*;import com.bjfu.senzhi.entity.identify.IdentifyTask;
import com.bjfu.senzhi.service.RoleService;import com.bjfu.senzhi.dto.DeleteResult;import com.bjfu.senzhi.exception.BizException;
import org.junit.*;import static org.junit.Assert.*;import java.util.*;import java.lang.reflect.Proxy;
import org.springframework.transaction.*;import org.springframework.transaction.support.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;import org.apache.ibatis.session.Configuration;import java.io.InputStream;
public class IdentifyTaskDeletionTest {
 IdentifyTaskDeletionService service;Map<Long,Boolean> deleted;boolean permission=true;int begins,commits,rollbacks;List<String> events;
 @Before public void setup(){IdentifyFileServiceTest.login(7L);deleted=new HashMap<>();for(long i=1;i<=4;i++)deleted.put(i,false);events=new ArrayList<>();
  IdentifyTaskMapper tasks=(IdentifyTaskMapper)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{IdentifyTaskMapper.class},(o,m,a)->{assertTrue(TransactionSynchronizationManager.isActualTransactionActive());events.add(m.getName());Long id=(Long)a[0];if(!Long.valueOf(7).equals(a[1])||id==4||!deleted.containsKey(id)||deleted.get(id))return null;return new IdentifyTask();});
  IdentifyTaskDeleteMapper mapper=(id,actor)->{assertEquals("lockOwned",events.get(events.size()-1));assertEquals(Long.valueOf(7),actor);if(id==2)return 0;deleted.put(id,true);if(id==3)throw new IllegalStateException("SQL secret must not escape");return 1;};
  RoleService roles=(RoleService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{RoleService.class},(o,m,a)->permission);
  PlatformTransactionManager tx=new AbstractPlatformTransactionManager(){Map<Long,Boolean> snapshot;
   protected Object doGetTransaction(){return new Object();}protected void doBegin(Object t,TransactionDefinition d){assertEquals(TransactionDefinition.PROPAGATION_REQUIRES_NEW,d.getPropagationBehavior());begins++;snapshot=new HashMap<>(deleted);}
   protected void doCommit(DefaultTransactionStatus s){commits++;}protected void doRollback(DefaultTransactionStatus s){rollbacks++;deleted.clear();deleted.putAll(snapshot);}
  };service=new IdentifyTaskDeletionService(tasks,mapper,roles,tx);
 }
 @After public void clean(){RequestContextHolder.resetRequestAttributes();}
 @Test public void batchPartiallySucceedsAndRollsBackFailedItem(){DeleteResult r=service.deleteMine(Arrays.asList(1L,2L,3L,4L));assertEquals(1,r.getSuccessCount());assertEquals(3,r.getFailList().size());assertEquals(4,r.getTotal());assertTrue(deleted.get(1L));assertFalse(deleted.get(3L));assertEquals(4,begins);assertEquals(3,commits);assertEquals(1,rollbacks);assertEquals("已有有效识别结果或关联记录，不能删除",r.getFailList().get(0).getReason());assertEquals("删除失败，请稍后重试",r.getFailList().get(1).getReason());}
 @Test public void duplicateRequestCannotCountTwoSuccesses(){DeleteResult r=service.deleteMine(Arrays.asList(1L,1L));assertEquals(1,r.getSuccessCount());assertEquals(1,r.getFailList().size());}
 @Test public void noPermissionDoesNotStartTransaction(){permission=false;try{service.deleteMine(Arrays.asList(1L));fail();}catch(BizException e){assertEquals(403,e.getCode());}assertEquals(0,begins);}
 @Test public void noLoginRejected(){RequestContextHolder.resetRequestAttributes();try{service.deleteMine(Arrays.asList(1L));fail();}catch(BizException e){assertEquals(401,e.getCode());}}
 @Test public void nullIdsCannotBeSilentlySkipped(){try{service.deleteMine(Arrays.asList(1L,null));fail();}catch(BizException e){assertEquals(422,e.getCode());}assertEquals(0,begins);}
 @Test public void SQLPreservesAllResultsAndScopesOwner()throws Exception{Configuration c=new Configuration();String p="mybatis/mapper/IdentifyTaskDeleteMapper.xml";try(InputStream in=getClass().getClassLoader().getResourceAsStream(p)){new XMLMapperBuilder(in,c,p,c.getSqlFragments()).parse();}String sql=c.getMappedStatement("com.bjfu.senzhi.mapper.identify.IdentifyTaskDeleteMapper.deleteEmptyOwned").getBoundSql(new HashMap<>()).getSql().toLowerCase();assertTrue(sql.contains("deleted=1"));assertTrue(sql.contains("submitter_id=?"));assertTrue(sql.contains("not exists"));assertTrue(sql.contains("r.task_id=identify_task.id"));assertFalse(sql.contains("r.deleted"));assertFalse(sql.contains("delete from"));}
}
