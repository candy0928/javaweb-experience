package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.service.*;import com.bjfu.senzhi.service.identify.*;import com.bjfu.senzhi.service.impl.FieldReferenceIntegration;import com.bjfu.senzhi.mapper.FieldReferenceMapper;import com.bjfu.senzhi.entity.identify.*;import com.bjfu.senzhi.dto.identify.IdentifyTaskDetail;import com.bjfu.senzhi.exception.BizException;
import org.junit.*;import org.springframework.web.context.request.*;import java.lang.reflect.*;import java.util.*;import static org.junit.Assert.*;
public class FieldIdentificationSourceTest {
 FieldReferenceIntegration integration;IdentifyTask task;IdentifyResult result;boolean fileAvailable=true;
 @Before public void setup()throws Exception{
  RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new IdentifyFileControllerTest().request(7L,new byte[0],true)));
  integration=new FieldReferenceIntegration();task=new IdentifyTask();task.id=40L;task.fileId=60L;task.status="SUCCESS";result=new IdentifyResult();result.id=20L;result.taskId=40L;
  set("db",proxy(FieldReferenceMapper.class,(p,m,a)->Long.valueOf(20).equals(a[0])?40L:null));
  set("identifications",proxy(IdentifyTaskService.class,(p,m,a)->{assertEquals("detailMine",m.getName());assertEquals(Long.valueOf(40),a[0]);return new IdentifyTaskDetail(task,result==null?Collections.emptyList():Collections.singletonList(result));}));
  set("files",proxy(IdentifyFileService.class,(p,m,a)->{assertEquals("metadataMine",m.getName());assertEquals(Long.valueOf(7),a[0]);assertEquals(Long.valueOf(60),a[1]);if(!fileAvailable)throw new BizException(404,"missing");return new FileInfo();}));
 }
 Object proxy(Class<?> c,InvocationHandler h){return Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{c},h);}
 void set(String name,Object value)throws Exception{Field f=integration.getClass().getDeclaredField(name);f.setAccessible(true);f.set(integration,value);}
 void reject(int code,Long id,Long actor){try{integration.identificationFile(id,actor);fail();}catch(BizException e){assertEquals(code,e.getCode());}}
 @After public void done(){RequestContextHolder.resetRequestAttributes();}
 @Test public void resultMapsToOwnedTaskAndOriginal(){assertEquals(Long.valueOf(60),integration.identificationFile(20L,7L));reject(404,40L,7L);}
 @Test public void actorCannotBeSubstituted(){reject(403,20L,8L);}
 @Test public void unsuccessfulTaskDenied(){task.status="FAILED";reject(409,20L,7L);}
 @Test public void deletedResultMissingFromServiceDenied(){result=null;reject(404,20L,7L);}
 @Test public void originalFileOwnershipValidated(){fileAvailable=false;reject(404,20L,7L);}
}
