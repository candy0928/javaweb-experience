package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.dto.identify.IndividualView;
import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.entity.identify.IdentifyResult;
import com.bjfu.senzhi.entity.identify.IdentifyTask;
import com.bjfu.senzhi.mapper.identify.IdentifySpecialMapper;
import com.bjfu.senzhi.service.identify.IdentifyFileService;
import com.bjfu.senzhi.service.identify.IdentifyPageService;
import com.bjfu.senzhi.service.identify.IdentifySpecialService;
import com.bjfu.senzhi.service.identify.IndividualService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import static org.junit.Assert.*;

/**
 * 个体比对模拟置信度：命中演示样例写0.9500，未命中不生成，详情从库透传。
 * 纯内存：DAO用动态代理捕获insert的IdentifyResult，无Spring/JDBC/网络。
 * 注意：SHA-256相同仅代表图片副本一致，不代表真实个体相似度。
 */
public class IdentifyMatchConfidenceTest {
    static final String SHA="match-demo-sha-256";
    static final ObjectMapper JSON=new ObjectMapper();

    @Before public void login(){
        com.bjfu.senzhi.entity.SysUser actor=new com.bjfu.senzhi.entity.SysUser();actor.setId(7L);
        Map<String,Object> attrs=new HashMap<>();attrs.put("loginUser",actor);
        HttpServletRequest request=(HttpServletRequest)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{HttpServletRequest.class},(o,m,a)->{
            if("getAttribute".equals(m.getName()))return attrs.get(a[0]);
            if("setAttribute".equals(m.getName())){attrs.put((String)a[0],a[1]);return null;}
            Class<?> rt=m.getReturnType();return rt==boolean.class?false:rt==int.class?0:null;
        });
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
    @After public void clean(){RequestContextHolder.resetRequestAttributes();}

    private com.bjfu.senzhi.service.RoleService allowRoles(){
        return (com.bjfu.senzhi.service.RoleService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{com.bjfu.senzhi.service.RoleService.class},(o,m,a)->"hasFunc".equals(m.getName())?Boolean.TRUE:null);
    }
    private IndividualService individuals(){
        IndividualView i=new IndividualView();i.setId(11L);i.setSpeciesId(6L);i.setOrgId(2L);i.setIndividualCode("ORG1-IND-1");i.setIndividualName("演示个体");
        return (IndividualService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{IndividualService.class},(o,m,a)->"getIndividual".equals(m.getName())?i:null);
    }
    private FileInfo image(String sha){FileInfo f=new FileInfo();f.setMediaType("IMAGE");f.setSha256(sha);return f;}
    private IdentifyFileService files(String fileSha,String refSha){
        return (IdentifyFileService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{IdentifyFileService.class},(o,m,a)->{
            if("metadataMine".equals(m.getName())){Long id=(Long)a[1];return image(id==100L?fileSha:refSha);}
            return null;
        });
    }
    private com.bjfu.senzhi.service.IdentifyTaskService tasks(){
        return (com.bjfu.senzhi.service.IdentifyTaskService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{com.bjfu.senzhi.service.IdentifyTaskService.class},(o,m,a)->"createTask".equals(m.getName())?77L:null);
    }
    /** 捕获 insert 的实体；lockOwned 返回可写的 INDIVIDUAL_MATCH 任务。 */
    private IdentifySpecialMapper mapper(IdentifyResult[] captured,int[] inserts){
        return (IdentifySpecialMapper)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{IdentifySpecialMapper.class},(o,m,a)->{
            switch(m.getName()){
                case "insert": captured[0]=(IdentifyResult)a[0];captured[0].id=1L;inserts[0]++;return 1;
                case "finish": return 1;
                case "resultCount": return 0;
                case "lockOwned": {IdentifyTask t=new IdentifyTask();t.id=(Long)a[0];t.taskType="INDIVIDUAL_MATCH";t.status="PENDING";t.orgId=2L;return t;}
                default: return null;
            }
        });
    }
    private IdentifySpecialService service(IdentifySpecialMapper db,String fileSha,String refSha){
        return new IdentifySpecialService(db,tasks(),files(fileSha,refSha),individuals(),allowRoles());
    }

    /** 命中同图副本：写入0.9500，保留物种/个体编号/快照，描述明确SHA不代表身份。 */
    @Test public void matchedCopyPersistsFixedConfidence()throws Exception{
        IdentifyResult[] captured=new IdentifyResult[1];int[] inserts={0};
        Long task=service(mapper(captured,inserts),SHA,SHA).createComparison(100L,11L,200L);
        assertNotNull(task);
        assertEquals(1,inserts[0]);
        assertNotNull(captured[0]);
        assertEquals(0,new BigDecimal("0.9500").compareTo(captured[0].score));
        assertEquals(Long.valueOf(6),captured[0].speciesId);
        assertEquals("ORG1-IND-1",captured[0].individualCode);
        assertTrue(captured[0].description.contains("SHA256_IDENTICAL_IMAGE_COPY"));
        assertTrue(captured[0].description.contains("不代表同一生物个体"));
    }

    /** 未命中(SHA不同)：不产生结果、不写置信度，任务保持待人工确认。 */
    @Test public void unmatchedCopyDoesNotGenerateConfidence(){
        IdentifyResult[] captured=new IdentifyResult[1];int[] inserts={0};
        Long task=service(mapper(captured,inserts),SHA,"different-sha").createComparison(100L,11L,200L);
        assertNotNull(task);
        assertEquals("未命中不应写入结果",0,inserts[0]);
        assertNull("未命中不应生成置信度",captured[0]);
    }

    /** 相同样例重复执行：分数固定可复现，精度与动物/植物/无人机一致。 */
    @Test public void repeatedMatchedCopyIsReproducible(){
        for(int i=0;i<3;i++){
            IdentifyResult[] captured=new IdentifyResult[1];int[] inserts={0};
            service(mapper(captured,inserts),SHA,SHA).createComparison(100L,11L,200L);
            assertEquals(new BigDecimal("0.9500"),captured[0].score.setScale(4));
        }
    }

    /** 详情读取：score 从库结果原值透传到视图，不在展示层改名或伪造。 */
    @Test public void detailReadsStoredScore(){
        IdentifyResult stored=new IdentifyResult();stored.id=1L;stored.taskId=77L;stored.score=new BigDecimal("0.9500");stored.speciesId=6L;stored.individualCode="ORG1-IND-1";stored.resultSource="SIMULATED";
        IdentifyTask task=new IdentifyTask();task.id=77L;task.taskType="INDIVIDUAL_MATCH";task.status="SUCCESS";task.mediaType="IMAGE";task.fileId=100L;
        com.bjfu.senzhi.service.IdentifyTaskService tasksSvc=(com.bjfu.senzhi.service.IdentifyTaskService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{com.bjfu.senzhi.service.IdentifyTaskService.class},(o,m,a)->"detailMine".equals(m.getName())?new com.bjfu.senzhi.dto.identify.IdentifyTaskDetail(task,java.util.Arrays.asList(stored)):null);
        IdentifyFileService filesSvc=(IdentifyFileService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{IdentifyFileService.class},(o,m,a)->"metadataMine".equals(m.getName())?image(null):null);
        com.bjfu.senzhi.mapper.identify.IdentifyPageMapper reviews=(com.bjfu.senzhi.mapper.identify.IdentifyPageMapper)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{com.bjfu.senzhi.mapper.identify.IdentifyPageMapper.class},(o,m,a)->"deletionStateOwned".equals(m.getName()) ? java.util.Collections.emptyMap() : java.util.Collections.emptyList());
        IdentifyPageService page=new IdentifyPageService(tasksSvc,filesSvc,allowRoles(),reviews);
        @SuppressWarnings("unchecked") Map<String,Object> view=page.detail(77L);
        @SuppressWarnings("unchecked") Map<String,Object> row=(Map<String,Object>)((java.util.List<?>)view.get("results")).get(0);
        assertEquals(0,new BigDecimal("0.9500").compareTo((BigDecimal)row.get("score")));
        assertEquals("INDIVIDUAL_MATCH",view.get("taskType"));
    }
}
