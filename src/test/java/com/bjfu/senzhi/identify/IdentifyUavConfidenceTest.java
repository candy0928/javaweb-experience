package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.entity.identify.IdentifyResult;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.identify.IdentifySpecialMapper;
import com.bjfu.senzhi.service.identify.IdentifyPageService;
import com.bjfu.senzhi.service.identify.IdentifySpecialService;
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
 * 无人机计数模拟置信度：验收点1/2/5/6/7。
 * 纯内存：DAO 用动态代理捕获 insert 的 IdentifyResult，无 Spring/JDBC/网络。
 */
public class IdentifyUavConfidenceTest {
    static final String DEMO_SHA="1cd2b6b886558558c12ab100f525a34e4269f2a556f0416cab982aeb00eb8a62";
    static final String BOXES="[[0.671,0.052,0.710,0.178]]";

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

    /** 允许IDENTIFY的RoleService，避免actor()权限校验NPE。 */
    private com.bjfu.senzhi.service.RoleService allowRoles(){
        return (com.bjfu.senzhi.service.RoleService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{com.bjfu.senzhi.service.RoleService.class},(o,m,a)->"hasFunc".equals(m.getName())?Boolean.TRUE:null);
    }

    /** 命中演示SHA的saveCount应随结果写入固定置信度，保留数量与框。 */
    @Test public void matchedSamplePersistsFixedConfidenceWithCountAndBoxes()throws Exception{
        IdentifyResult[] captured=new IdentifyResult[1];
        IdentifySpecialMapper db=mapper(captured);
        IdentifySpecialService svc=new IdentifySpecialService(db,null,null,null,allowRoles());
        Long id=svc.saveCount(7L,1,BOXES,"依据",IdentifyPageService.SIMULATED_SPECIES_SCORE);
        assertNotNull(id);
        assertNotNull(captured[0]);
        assertEquals(0,new BigDecimal("0.9500").compareTo(captured[0].score));
        assertEquals(Integer.valueOf(1),captured[0].targetCount);
        assertEquals(new ObjectMapper().readTree(BOXES),new ObjectMapper().readTree(captured[0].boxesJson));
        // resultSource 由 Mapper XML 的 SQL 字面量 'SIMULATED' 写入，不经 Java 实体，此处不断言。
    }

    /** 相同样例重复调用，分数一致且可复现（精度与动物/植物相同）。 */
    @Test public void repeatedMatchedSampleIsReproducible(){
        for(int i=0;i<2;i++){
            IdentifyResult[] captured=new IdentifyResult[1];
            IdentifySpecialService svc=new IdentifySpecialService(mapper(captured),null,null,null,allowRoles());
            svc.saveCount(7L,1,BOXES,"依据",IdentifyPageService.SIMULATED_SPECIES_SCORE);
            assertEquals(new BigDecimal("0.9500"),captured[0].score.setScale(4));
        }
    }

    /** 未传分数（手动保存入口）不得写入置信度，避免虚构0%或默认值。 */
    @Test public void noConfidenceWhenNotSupplied(){
        IdentifyResult[] captured=new IdentifyResult[1];
        IdentifySpecialService svc=new IdentifySpecialService(mapper(captured),null,null,null,allowRoles());
        svc.saveCount(7L,1,BOXES,"依据");
        assertNull("未命中/未指定时不应生成置信度",captured[0].score);
    }

    /** 动物/植物共用的常量未被改动，仍为0.9500。 */
    @Test public void sharedConstantMatchesAnimalPlantValue(){
        assertEquals(new BigDecimal("0.9500"),IdentifyPageService.SIMULATED_SPECIES_SCORE);
    }

    /** validateBoxes 回归：置信度改动不影响矩形框校验。 */
    @Test public void boxValidationUnaffected()throws Exception{
        IdentifySpecialService.validateBoxes(1,new ObjectMapper().readTree(BOXES));
    }

    /** 仅捕获 insert 的实体，finish 返回1，其余方法返回安全默认值。 */
    private IdentifySpecialMapper mapper(IdentifyResult[] captured){
        return (IdentifySpecialMapper)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{IdentifySpecialMapper.class},(o,m,a)->{
            if("insert".equals(m.getName())){
                IdentifyResult r=(IdentifyResult)a[0];captured[0]=r;r.id=1L;return 1;
            }
            if("finish".equals(m.getName()))return 1;
            if("resultCount".equals(m.getName()))return 0;
            if("lockOwned".equals(m.getName())){
                com.bjfu.senzhi.entity.identify.IdentifyTask t=new com.bjfu.senzhi.entity.identify.IdentifyTask();
                t.id=(Long)a[0];t.taskType="UAV_COUNT";t.status="PENDING";t.orgId=2L;return t;
            }
            return null;
        });
    }
}
