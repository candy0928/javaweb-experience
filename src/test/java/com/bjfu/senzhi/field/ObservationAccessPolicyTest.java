package com.bjfu.senzhi.field;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.mapper.FieldMapper;
import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.service.impl.ObservationAccessPolicy;
import org.junit.*;
import java.lang.reflect.*;
import java.util.*;
import static org.junit.Assert.*;
public class ObservationAccessPolicyTest {
 ObservationAccessPolicy policy;Observation observation;FieldTask task;String role="USER",status="ENABLED";boolean executable=true;List<Long> orgs=Collections.emptyList();
 interface Call{Object run(String name,Object[] args);}
 <T>T stub(Class<T> type,Call call){return type.cast(Proxy.newProxyInstance(type.getClassLoader(),new Class[]{type},(p,m,a)->call.run(m.getName(),a)));}
 void set(String name,Object value)throws Exception{Field f=ObservationAccessPolicy.class.getDeclaredField(name);f.setAccessible(true);f.set(policy,value);}
 @Before public void setup()throws Exception{
  policy=new ObservationAccessPolicy();observation=new Observation();observation.setId(1L);observation.setUserId(8L);observation.setTaskId(2L);observation.setPublicScope("PUBLIC");task=new FieldTask();task.setExecutorId(9L);task.setOrgId(1L);
  set("db",stub(FieldMapper.class,(n,a)->n.equals("getObservation")?observation:task));
  set("users",stub(UserService.class,(n,a)->{SysUser u=new SysUser();u.setId((Long)a[0]);u.setStatus(status);return u;}));
  set("roles",stub(RoleService.class,(n,a)->role.equals(a[1])));
  set("references",stub(FieldIntegration.class,(n,a)->n.equals("mayExecute")?executable:role.equals("ORG_MANAGER")?orgs:Collections.emptyList()));
 }
 boolean read(Long actor){return policy.canRead(actor,"OBSERVATION",1L);}
 @Test public void ownerCanRead(){assertTrue(read(8L));}
 @Test public void executorCanRead(){assertTrue(read(9L));}
 @Test public void revokedExecutorCannotRead(){executable=false;assertFalse(read(9L));}
 @Test public void sameOrganizationManagerCanRead(){role="ORG_MANAGER";orgs=Arrays.asList(1L);assertTrue(read(10L));}
 @Test public void otherOrganizationManagerCannotRead(){role="ORG_MANAGER";orgs=Arrays.asList(2L);assertFalse(read(10L));}
 @Test public void administratorsCanRead(){for(String r:Arrays.asList("ADMIN","SUPER_ADMIN")){role=r;assertTrue(read(10L));}}
 @Test public void publicDoesNotPermitVisitorsOrUnrelatedUsers(){assertFalse(read(null));assertFalse(read(10L));}
 @Test public void disabledOwnerCannotRead(){status="DISABLED";assertFalse(read(8L));}
 @Test public void deletedObservationCannotReadEvenForAdmin(){observation=null;role="ADMIN";assertFalse(read(10L));}
 @Test public void deletedTaskCannotGrantExecutorOrManager(){task=null;assertFalse(read(9L));role="ORG_MANAGER";orgs=Arrays.asList(1L);assertFalse(read(10L));assertTrue(read(8L));}
 @Test public void personalObservationDoesNotGrantManagerAccess(){observation.setTaskId(null);role="ORG_MANAGER";orgs=Arrays.asList(1L);assertFalse(read(10L));}
 @Test public void wrongTypeAndBadIdsAreRejected(){assertFalse(policy.canRead(8L,"POST",1L));assertFalse(policy.canRead(8L,"OBSERVATION",0L));assertFalse(read(0L));}
}
