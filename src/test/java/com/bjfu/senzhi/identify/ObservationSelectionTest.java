package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.mapper.identify.ObservationSelectionMapper;
import com.bjfu.senzhi.entity.identify.Individual;
import org.junit.*;import java.lang.reflect.*;import static org.junit.Assert.*;
public class ObservationSelectionTest {
 IndividualServiceTest f; Individual row;
 @Before public void setup()throws Exception{f=new IndividualServiceTest();f.setup();Long id=f.create();row=f.db.rows.get(id);
  Field field=f.service.getClass().getDeclaredField("selections");field.setAccessible(true);field.set(f.service,Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{ObservationSelectionMapper.class},(p,m,a)->m.getName().equals("lock")?row:null));
 }
 @After public void done(){f.done();}
 @Test public void personalOwnerCanLink(){assertNotNull(f.service.validateObservationSelection(row.getId(),6L,null));}
 @Test public void sameUnitOtherCreatorCannotLinkPersonal(){row.setCreateBy(8L);f.reject(409,()->f.service.validateObservationSelection(row.getId(),6L,null));}
 @Test public void noUnitDoesNotBypassCreator(){row.setCreateBy(8L);row.setOrgId(null);f.reject(409,()->f.service.validateObservationSelection(row.getId(),6L,null));}
 @Test public void taskSameUnitAllowsOtherCreator(){row.setCreateBy(8L);assertNotNull(f.service.validateObservationSelection(row.getId(),6L,2L));}
 @Test public void taskOtherUnitDeniedEvenOwner(){row.setOrgId(5L);f.reject(409,()->f.service.validateObservationSelection(row.getId(),6L,2L));}
 @Test public void taskNoUnitDenied(){row.setOrgId(null);f.reject(409,()->f.service.validateObservationSelection(row.getId(),6L,2L));}
 @Test public void wrongSpeciesDenied(){f.reject(422,()->f.service.validateObservationSelection(row.getId(),10L,null));}
 @Test public void missingDenied(){row=null;f.reject(404,()->f.service.validateObservationSelection(1L,6L,null));}
}
