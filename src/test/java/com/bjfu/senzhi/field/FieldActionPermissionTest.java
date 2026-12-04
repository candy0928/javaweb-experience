package com.bjfu.senzhi.field;
import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.service.impl.FieldTaskServiceImpl;
import com.bjfu.senzhi.mapper.FieldMapper;
import com.bjfu.senzhi.exception.BizException;
import org.springframework.beans.factory.ObjectProvider;
import org.junit.*;import java.util.*;import java.lang.reflect.*;import static org.junit.Assert.*;
public class FieldActionPermissionTest {
 private final List<String> calls=new ArrayList<>();private boolean allowed=true;private FieldTaskServiceImpl service;
 @Before public void setup()throws Exception{
  service=new FieldTaskServiceImpl();
  RoleService role=(RoleService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{RoleService.class},(p,m,a)->{if(m.getName().equals("hasFuncForUpdate")){calls.add("USER:"+a[1]);return allowed;}throw new AssertionError(m.getName());});
  ObjectProvider<RoleService> provider=(ObjectProvider<RoleService>)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{ObjectProvider.class},(p,m,a)->role);
  FieldMapper db=(FieldMapper)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{FieldMapper.class},(p,m,a)->{calls.add(m.getName());throw new BizException(404,"test stop after lock ordering");});
  for(Object[] pair:new Object[][]{{"roles",provider},{"db",db}}){Field f=service.getClass().getDeclaredField((String)pair[0]);f.setAccessible(true);f.set(service,pair[1]);}
 }
 private void action(String a,int code){try{service.action(1L,a,null,"test",1,1L);fail();}catch(BizException e){assertEquals(code,e.getCode());}}
 @Test public void publishLocksUserBeforeTask(){action("publish",404);assertEquals(Arrays.asList("USER:TASK_MANAGE","lockTask"),calls);}
 @Test public void acceptanceLocksBothPermissionsBeforeTask(){action("pass",404);assertEquals(Arrays.asList("USER:TASK_MANAGE","USER:ACCEPT","lockTask"),calls);}
 @Test public void executorLocksBeforeTask(){action("start",404);assertEquals(Arrays.asList("USER:TASK_EXEC","lockTask"),calls);}
 @Test public void revokedPermissionNeverLocksOrWritesTask(){allowed=false;action("publish",403);assertEquals(Collections.singletonList("USER:TASK_MANAGE"),calls);}
}
