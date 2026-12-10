package com.bjfu.senzhi.field;

import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.FieldMapper;
import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.service.impl.*;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.*;
import org.springframework.context.annotation.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.*;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import javax.sql.DataSource;
import org.junit.*;
import java.util.*;
import static org.junit.Assert.*;

/** 仅对显式指定的隔离测试库运行。测试替身绝不放入生产Spring扫描路径。 */
public class FieldDatabaseTest {
    static AnnotationConfigApplicationContext context;
    static FieldTaskService service;static FieldMapper db;static boolean historyFails;static boolean areaActive=true;
    @Configuration @EnableTransactionManagement
    public static class Config {
        @Bean public DataSource dataSource(){
            com.bjfu.senzhi.support.TestDatabaseGuard.requireIsolatedUrl(System.getProperty("m8.test.jdbcUrl"));
            return new DriverManagerDataSource(System.getProperty("m8.test.jdbcUrl"),"root",System.getProperty("m8.test.password"));
        }
        @Bean public PlatformTransactionManager transactionManager(){return new DataSourceTransactionManager(dataSource());}
        @Bean public SqlSessionFactory factory()throws Exception{
            SqlSessionFactoryBean f=new SqlSessionFactoryBean();f.setDataSource(dataSource());
            org.apache.ibatis.session.Configuration c=new org.apache.ibatis.session.Configuration();c.setMapUnderscoreToCamelCase(true);f.setConfiguration(c);
            f.setMapperLocations(new org.springframework.core.io.Resource[]{new ClassPathResource("mybatis/mapper/FieldMapper.xml")});return f.getObject();
        }
        @Bean public FieldMapper mapper()throws Exception{return new SqlSessionTemplate(factory()).getMapper(FieldMapper.class);}
        @Bean public com.bjfu.senzhi.service.identify.IndividualService individuals(){return (com.bjfu.senzhi.service.identify.IndividualService)java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{com.bjfu.senzhi.service.identify.IndividualService.class},(proxy,method,args)->{throw new UnsupportedOperationException("Individual not used by legacy field tests");});}
        @Bean public FieldTaskService service(){return new FieldTaskServiceImpl();}
        @Bean public RoleService roles(){return new RoleService(){
            public boolean hasRole(Long u,String r){return (u==101&&"ORG_MANAGER".equals(r))||(u==102&&"FIELD_WORKER".equals(r))||(u==100&&"SUPER_ADMIN".equals(r));}
            public boolean hasAnyRole(Long u,String... rs){for(String r:rs)if(hasRole(u,r))return true;return false;}
            public boolean hasFunc(Long u,String p){return u==101||u==100||(u==102&&"TASK_EXEC".equals(p));}
            @Override public boolean hasFuncForUpdate(Long u,String c){return hasFunc(u,c);}
            public Set<String> rolesOf(Long u){return Collections.emptySet();}
            public Set<String> allFuncs(Long u){return Collections.emptySet();}
            public List<RoleOption> allRoles(){return Collections.emptyList();}
            public List<RoleOption> allRoles(boolean includeSuper){return allRoles();}
            public void grant(Long u,String r,Long o){throw new UnsupportedOperationException();}
            public void revoke(Long u,String r,Long o,String why){throw new UnsupportedOperationException();}
        };}
        @Bean public BizHistoryService histories(){return new BizHistoryService(){
            public void record(String type,Long id,String from,String to,String identity,String why){if(historyFails)throw new BizException(500,"test history failure");}
            public void record(String type,Long id,String from,String to){record(type,id,from,to,null,null);}
        };}
        @Bean public FieldIntegration integration(){return new FieldIntegration(){
            public void registerSamples(Observation observation) { /* File and sample services are external here. */ }
            public Area area(Long area,Long site,Long project,Long actor){Area a=new Area();a.orgId=1L;a.version="test-v1";a.active=areaActive;a.boundaryJson="[[116,40],[116.1,40],[116.1,40.1],[116,40.1],[116,40]]";return a;}
            public List<Long> managedOrganizations(Long u){return u==101?Arrays.asList(1L):Collections.<Long>emptyList();}
            public List<Long> executableAreas(Long u){return u==102?Arrays.asList(1L):Collections.<Long>emptyList();}
            public boolean mayExecute(Long u,Long org,Long area){return u==102&&org==1&&area==1;}
            public boolean speciesExists(Long id){return id==1;}
            public Media media(List<Observation> obs){Media m=new Media();m.images=obs.size();return m;}
            public Long identificationFile(Long id,Long actor){return 123L;}
            public boolean maySaveIdentification(Long id,Long actor){return id!=null&&id>0&&id!=12&&actor==102;}
            public void attach(Observation o,List<Long> ids,Long actor){if(ids.contains(999L))throw new BizException(403,"forbidden attachment");}
            public Long upload(Observation o,java.io.InputStream content,long size,String name,String type,Long actor){return 123L;}
        };}
    }
    @BeforeClass public static void setup(){
        Assume.assumeNotNull(System.getProperty("m8.test.jdbcUrl"));
        context=new AnnotationConfigApplicationContext(Config.class);service=context.getBean(FieldTaskService.class);db=context.getBean(FieldMapper.class);
    }
    @AfterClass public static void close(){if(context!=null)context.close();}
    @Before public void resetFlag(){historyFails=false;areaActive=true;}
    private Long draft(){
        FieldTask t=new FieldTask();t.setName("集成测试"+UUID.randomUUID());t.setProjectId(1L);t.setWorkAreaId(1L);t.setExecType("GROUND");t.setPriority("NORMAL");
        t.setObjective("调查");t.setRequirements("照片1张");t.setStartTime(new Date());t.setEndTime(new Date(System.currentTimeMillis()+86400000));t.setMaxAccuracy(50d);t.setMinAudio(0);
        return service.saveDraft(null,t,101L);
    }
    private Long point(Long id){TaskPlanPoint p=new TaskPlanPoint();p.setName("A1");p.setSortNo(1);p.setPointType("WALK");p.setRequiredFlag(1);p.setLongitude(116.05);p.setLatitude(40.05);p.setArrivalRadius(50d);p.setMinPhotos(1);p.setInstructions("记录");service.savePoint(id,p,101L);return db.listTaskPlanPoint(id,1).get(0).getId();}
    private void action(Long id,String action,Long user){service.action(id,action,102L,"测试意见/总结",db.getFieldTask(id).getVersion(),user);}
    private void start(Long id){action(id,"publish",101L);action(id,"assign",101L);action(id,"accept",102L);action(id,"start",102L);}
    private Observation obs(Long task,Long point){Observation o=new Observation();o.setTaskId(task);o.setPointId(point);o.setTentativeName("待鉴定");o.setObservedAt(new Date());o.setQuantity(1);o.setHabitat("林地");o.setDescription("测试观察");o.setLongitude(116.05);o.setLatitude(40.05);o.setCoordinateSystem("WGS84");o.setLocationSource("SIMULATED");return o;}
    private void expect(int code,Runnable r){try{r.run();fail("Expected "+code);}catch(BizException e){assertEquals(code,e.getCode());}}
    @Test public void draftPageScopeAndUntrustedFields(){
        Long id=draft();FieldTask t=service.get(id,101L);assertEquals("DRAFT",t.getStatus());assertEquals(Long.valueOf(101),t.getCreateBy());
        expect(403,()->service.get(id,103L));
        assertEquals(0,service.page(new PageQuery(),Collections.<String,Object>emptyMap(),103L).getTotal());
        assertTrue(service.page(new PageQuery(999,999),Collections.<String,Object>emptyMap(),101L).getPageNum()>=1);
    }
    @Test public void incompletePublishAndUnauthorizedAction(){Long id=draft();expect(422,()->action(id,"publish",101L));point(id);expect(403,()->action(id,"publish",103L));assertEquals("DRAFT",db.getFieldTask(id).getStatus());}
    @Test public void historyFailureRollsBackBusiness(){Long id=draft();point(id);historyFails=true;expect(500,()->action(id,"publish",101L));assertEquals("DRAFT",db.getFieldTask(id).getStatus());assertNull(db.getFieldTask(id).getPlanSnapshot());historyFails=false;}
    @Test public void completeReturnCorrectAndAccept(){
        Long id=draft(),p=point(id);start(id);expect(422,()->action(id,"submit",102L));
        PointCheck c=new PointCheck();c.setPointId(p);c.setLongitude(116.05);c.setLatitude(40.05);c.setCoordinateSystem("WGS84");c.setLocationSource("SIMULATED");c.setAccuracy(5d);c.setLocatedAt(new Date());c.setReason("构造定位证据");
        Long check=service.check(id,c,102L);assertEquals("MANUAL_EXCEPTION",db.getPointCheck(check).getResult());
        Long observation=service.createObservation(obs(id,p),Collections.<Long>emptyList(),102L);service.submitObservation(observation,102L);
        expect(422,()->action(id,"submit",102L));service.approveException(check,"批准测试人工补位及材料例外",101L);action(id,"submit",102L);
        expect(403,()->action(id,"pass",102L));action(id,"return",101L);assertEquals("CORRECTING",db.getObservation(observation).getStatus());
        service.editObservation(observation,obs(id,p),Collections.<Long>emptyList(),102L);service.submitObservation(observation,102L);action(id,"submit",102L);action(id,"pass",101L);
        assertEquals("COMPLETED",db.getFieldTask(id).getStatus());assertEquals("APPROVED",db.getObservation(observation).getStatus());assertEquals(2,db.listTaskAcceptance(id,1).size());
        expect(409,()->service.editObservation(observation,obs(id,p),Collections.<Long>emptyList(),102L));expect(409,()->service.deleteOne(id,101L));
        Long revision=service.revise(id,"补充下一阶段调查",101L);assertEquals(id,db.getFieldTask(revision).getRevisionOf());assertEquals("DRAFT",db.getFieldTask(revision).getStatus());assertEquals("COMPLETED",db.getFieldTask(id).getStatus());assertEquals(1,db.listTaskPlanPoint(revision,1).size());
    }
    @Test public void attachmentFailureRollsBackObservation(){Long id=draft(),p=point(id);start(id);expect(403,()->service.createObservation(obs(id,p),Arrays.asList(999L),102L));assertTrue(db.listObservation(id,null).isEmpty());}
    @Test public void staleVersionAndReopenPreservesSnapshot(){Long id=draft();point(id);action(id,"publish",101L);String snapshot=db.getFieldTask(id).getPlanSnapshot();expect(409,()->service.action(id,"assign",102L,"",0,101L));action(id,"reopen",101L);assertEquals(Integer.valueOf(2),db.getFieldTask(id).getPlanVersion());assertEquals(snapshot,db.getFieldTask(id).getPlanSnapshot());assertEquals(1,db.listTaskPlanPoint(id,1).size());assertEquals(1,db.listTaskPlanPoint(id,2).size());}
    @Test public void pointSoftDeleteCanBeReadded(){Long id=draft(),p=point(id);service.removePlanItem(id,p,false,101L);assertTrue(db.listTaskPlanPoint(id,1).isEmpty());assertEquals(p,point(id));}
    @Test public void wrongTaskPointRejected(){Long id=draft(),p=point(id),other=draft();point(other);start(other);expect(422,()->service.createObservation(obs(other,p),Collections.<Long>emptyList(),102L));}
    @Test public void gpsEvidenceAndStaleFixRejected(){
        Long id=draft(),p=point(id);start(id);
        PointCheck c=new PointCheck();c.setPointId(p);c.setLongitude(116.05);c.setLatitude(40.05);c.setCoordinateSystem("WGS84");c.setLocationSource("GPS");c.setAccuracy(5d);c.setLocatedAt(new Date(0));
        expect(422,()->service.check(id,c,102L));c.setLocatedAt(new Date());Long check=service.check(id,c,102L);assertEquals("ARRIVED",db.getPointCheck(check).getResult());
        Long o=service.createObservation(obs(id,p),Collections.<Long>emptyList(),102L);service.submitObservation(o,102L);action(id,"submit",102L);action(id,"pass",101L);assertEquals("COMPLETED",db.getFieldTask(id).getStatus());
    }
    @Test public void draftPersistsTrustedOrganizationBeforePublish(){Long id=draft();assertEquals(Long.valueOf(1),db.getFieldTask(id).getOrgId());}
    @Test public void draftIgnoresForgedOrganization(){Long id=draft();FieldTask input=db.getFieldTask(id);input.setOrgId(999L);service.saveDraft(id,input,101L);assertEquals(Long.valueOf(1),db.getFieldTask(id).getOrgId());}
    @Test public void executorCannotCreateTaskEvenIfMember(){Long id=draft();FieldTask input=db.getFieldTask(id);expect(403,()->service.saveDraft(null,input,102L));}
    @Test public void identificationDuplicateConflictAndPrivate(){
        Observation o=obs(null,null);o.setSourceType("IDENTIFY");o.setSourceId(System.nanoTime());o.setSpeciesId(1L);
        Long id=service.createObservation(o,Collections.singletonList(123L),102L);expect(409,()->service.createObservation(o,Collections.singletonList(123L),102L));
        expect(403,()->service.getObservation(id,103L));assertEquals("PRIVATE",db.getObservation(id).getPublicScope());
        assertTrue(service.observations(new PageQuery(),102L).getTotal()>0);
        o.setSourceId(12L);expect(403,()->service.createObservation(o,Collections.<Long>emptyList(),102L));
    }
    @Test public void filteredExportAndStatisticsUseSameScope(){
        Long id=draft();Map<String,Object> f=new HashMap<>();f.put("keyword",db.getFieldTask(id).getName());f.put("status","DRAFT");f.put("workAreaId",1L);
        assertEquals(1,service.page(new PageQuery(),f,101L).getTotal());assertEquals(1,service.exportTasks(f,101L).size());assertEquals(1,((Number)service.statistics(f,101L).get(0).get("total")).intValue());
        assertTrue(service.exportTasks(f,103L).isEmpty());
    }
    @Test public void uavPlanAndFlightLifecycle(){
        Long id=draft();FieldTask t=db.getFieldTask(id);t.setExecType("UAV");service.saveDraft(id,t,101L);
        point(id);expect(422,()->action(id,"publish",101L));
        TaskPlanPoint p=db.listTaskPlanPoint(id,1).get(0);p.setPointType("TAKEOFF");service.savePoint(id,p,101L);p.setSortNo(2);p.setPointType("LANDING");service.savePoint(id,p,101L);
        TaskPlanLine line=new TaskPlanLine();line.setName("航线");line.setCoordinatesJson("[[116.05,40.05],[116.06,40.06]]");service.saveLine(id,line,101L);start(id);
        Long flight=service.flight(id,null,"plan","F-001","现场检查",null,102L);assertEquals("PLANNED",db.getTaskFlightLog(flight).getStatus());
        expect(409,()->service.flight(id,flight,"finish",null,"错误跳步",null,102L));
        service.flight(id,flight,"start",null,"开始记录",null,102L);service.flight(id,flight,"finish",null,"已完成",null,102L);
        TaskFlightLog f=db.getTaskFlightLog(flight);assertEquals("FINISHED",f.getStatus());assertNotNull(f.getStartTime());assertNotNull(f.getEndTime());
        expect(409,()->service.flight(id,flight,"start",null,"重复开始",null,102L));
        historyFails=true;expect(500,()->service.flight(id,null,"plan","F-ROLLBACK","失败回滚",null,102L));historyFails=false;assertEquals(1,db.listTaskFlightLog(id,1).size());
    }
    @Test public void childPaginationClampsAndDoesNotLoseEvidence(){
        Long id=draft();point(id);TaskPlanPoint p=db.listTaskPlanPoint(id,1).get(0);
        for(int i=2;i<=12;i++){p.setSortNo(i);service.savePoint(id,p,101L);}
        Map<String,Integer> pages=new HashMap<>();pages.put("points",999);Map<String,Object> detail=service.pageDetail(id,pages,101L);
        PageResult<?> result=(PageResult<?>)detail.get("pointsPage");assertEquals(2,result.getPageNum());assertEquals(12,result.getTotal());assertEquals(2,result.getList().size());assertEquals(12,((List<?>)service.detail(id,101L).get("points")).size());
    }
    @Test public void mediaUploadValidatesOwnershipStateAndBounds(){
        Long id=service.createObservation(obs(null,null),Collections.<Long>emptyList(),102L);
        expect(403,()->service.uploadMedia(id,new java.io.ByteArrayInputStream(new byte[]{1}),1,"a.jpg","IMAGE",103L));
        expect(422,()->service.uploadMedia(id,new java.io.ByteArrayInputStream(new byte[]{1}),0,"a.jpg","IMAGE",102L));
        expect(422,()->service.uploadMedia(id,new java.io.ByteArrayInputStream(new byte[]{1}),1,"../a.jpg","IMAGE",102L));
        assertEquals(Long.valueOf(123),service.uploadMedia(id,new java.io.ByteArrayInputStream(new byte[]{1}),1,"a.jpg","IMAGE",102L));
        service.submitObservation(id,102L);expect(409,()->service.uploadMedia(id,new java.io.ByteArrayInputStream(new byte[]{1}),1,"a.jpg","IMAGE",102L));
    }
    @Test public void inactiveAreaBlocksNewPlanAndPublishButPreservesInFlight(){
        Long id=draft();point(id);Long pending=draft();point(pending);
        action(id,"publish",101L);action(id,"assign",101L);areaActive=false;
        expect(409,()->draft());expect(409,()->point(pending));expect(409,()->action(pending,"publish",101L));
        TaskPlanLine line=new TaskPlanLine();line.setName("停用样线");line.setCoordinatesJson("[[116.05,40.05],[116.06,40.06]]");expect(409,()->service.saveLine(pending,line,101L));
        action(id,"accept",102L);action(id,"start",102L);
        Long observation=service.createObservation(obs(id,null),Collections.emptyList(),102L);
        assertEquals("EXECUTING",service.get(id,102L).getStatus());assertNotNull(service.getObservation(observation,102L));
        assertFalse(service.exportTasks(Collections.emptyMap(),101L).isEmpty());assertFalse(service.statistics(Collections.emptyMap(),101L).isEmpty());
    }
    @Test public void outsideObservationRequiresExplicitException(){
        Long id=draft();point(id);start(id);Observation o=obs(id,null);o.setLongitude(117d);
        expect(422,()->service.createObservation(o,Collections.emptyList(),102L));o.setExceptionReason("现场绕行，提交验收人确认");
        Long saved=service.createObservation(o,Collections.emptyList(),102L);assertTrue(db.getObservation(saved).getDescription().contains("超范围例外说明"));
    }
}

