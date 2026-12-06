package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.ExpertQuestionPrefill;
import com.bjfu.senzhi.dto.qa.IdentifySourceView;
import com.bjfu.senzhi.entity.ChatMessage;
import com.bjfu.senzhi.entity.ExpertQuestion;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.ChatMessageMapper;
import com.bjfu.senzhi.mapper.ExpertQuestionMapper;
import com.bjfu.senzhi.mapper.RoleMapper;
import com.bjfu.senzhi.mapper.qa.ExpertQuestionSourceMapper;
import com.bjfu.senzhi.service.identify.IdentifyFileService;
import com.bjfu.senzhi.service.impl.ExpertQuestionServiceImpl;
import com.bjfu.senzhi.service.qa.StaticSpeciesCards;
import org.junit.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.*;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.Assert.*;

/**
 * IDENTIFY 来源的专家问题：真实关联校验、权限、预填与持久化契约。
 * 全部使用Mock，不连接数据库；CHAT_MESSAGE 作为回归对照保留在同一组夹具中。
 */
public class ExpertQuestionIdentifySourceTest {
    private static final Long ACTOR=3L, OWNER=3L, OTHER_USER=8L;
    private static final Long RESULT_ID=7L, SPECIES_ID=1L, FILE_ID=9L, TASK_ID=5L;
    private ExpertQuestionServiceImpl service;
    private boolean askAllowed=true, fileOwned=true;
    private int identifyReads,fileChecks,writes,sourceLocks;
    private final List<Object[]> binds=new ArrayList<Object[]>();
    private ExpertQuestion saved;
    private String historyReason;

    private Object proxy(Class<?> type,InvocationHandler h){return Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{type},h);}
    private void field(String name,Object value)throws Exception{Field f=service.getClass().getDeclaredField(name);f.setAccessible(true);f.set(service,value);}
    private void login(long id){
        SysUser user=new SysUser();user.setId(id);user.setStatus("ENABLED");
        HttpServletRequest request=(HttpServletRequest)proxy(HttpServletRequest.class,(p,m,a)->m.getName().equals("getAttribute")?user:null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
    private IdentifySourceView identifySource(){
        IdentifySourceView v=new IdentifySourceView();v.setResultId(RESULT_ID);v.setTaskId(TASK_ID);
        v.setSpeciesId(SPECIES_ID);v.setFileId(FILE_ID);v.setTaskNo("ID-task-1");v.setTaskStatus("SUCCESS");
        v.setResultSource("SIMULATED");v.setConfidence(new BigDecimal("0.9231"));
        v.setDescription("叶片与银杏一致");return v;
    }
    @Before public void setup()throws Exception{
        service=new ExpertQuestionServiceImpl();login(ACTOR);
        field("roles",proxy(RoleService.class,(p,m,a)->m.getName().equals("hasFunc")?askAllowed:false));
        field("actorLocks",proxy(RoleMapper.class,(p,m,a)->null));
        field("notifications",proxy(NotifyService.class,(p,m,a)->true));
        field("sourceMessages",proxy(ChatMessageMapper.class,(p,m,a)->{
            if(m.getName().equals("questionBeforeBot"))return "如何辨认银杏？";
            if(m.getName().equals("lockOwnedBot"))sourceLocks++;
            if(!Long.valueOf(12).equals(a[0]))return null;
            ChatMessage bot=new ChatMessage();bot.setId(12L);bot.setMsgType("BOT");bot.setContent("这是模拟回答");return bot;
        }));
        // 模拟真实SQL的过滤语义：只有“结果属于当前用户”才返回记录。
        field("identifySources",proxy(ExpertQuestionSourceMapper.class,(p,m,a)->{
            identifyReads++;
            if(!Long.valueOf(RESULT_ID).equals(a[0]) || !Long.valueOf(OWNER).equals(a[1]))return null;
            return identifySource();
        }));
        field("speciesCards",new StaticSpeciesCards());
        field("files",proxy(IdentifyFileService.class,(p,m,a)->{
            if("metadataMine".equals(m.getName())){
                assertEquals(Long.valueOf(ACTOR),a[0]);fileChecks++;
                if(!fileOwned || !Long.valueOf(FILE_ID).equals(a[1]))throw new BizException(404,"文件不存在或无权访问");
                return null;
            }
            if("bind".equals(m.getName())){binds.add(a);return 1L;}
            throw new AssertionError(m.getName());
        }));
        field("mapper",proxy(ExpertQuestionMapper.class,(p,m,a)->{
            if(m.getName().equals("lockUser"))return ACTOR;
            if(m.getName().equals("insert")){writes++;saved=(ExpertQuestion)a[0];saved.setId(22L);return 1;}
            throw new AssertionError(m.getName());
        }));
        field("history",proxy(BizHistoryService.class,(p,m,a)->{
            if(m.getName().equals("record")){historyReason=(String)a[5];return null;}
            return null;
        }));
    }
    @After public void close(){RequestContextHolder.resetRequestAttributes();}
    private void denied(int code,Runnable action){try{action.run();fail();}catch(BizException e){assertEquals(code,e.getCode());}}

    // 1. CHAT_MESSAGE 原功能回归：预填、创建、仍写入BOT消息ID。
    @Test public void chatMessageStillPrefillsAndCreates(){
        ExpertQuestionPrefill p=service.prefill("CHAT_MESSAGE",12L,null,null,null);
        assertTrue(p.getBackground().contains("如何辨认银杏"));
        assertTrue(p.getBackground().contains("模拟回答"));
        assertEquals(Long.valueOf(22),service.createFromSource("标题","","","CHAT_MESSAGE",12L,null,null));
        assertEquals(Long.valueOf(12),saved.getFromChatMsgId());
        assertEquals(1,sourceLocks);
        assertTrue(historyReason.contains("BOT消息转专家，消息ID=12"));
        assertEquals(0,binds.size());
    }

    // 2. IDENTIFY 正常预填：物种名、任务、置信度、说明全部来自真实记录。
    @Test public void identifyPrefillsRealRecordAndAdoptsSpeciesAndFile(){
        ExpertQuestionPrefill p=service.prefill("IDENTIFY",RESULT_ID,SPECIES_ID,FILE_ID,null);
        assertEquals("IDENTIFY",p.getSourceType());
        assertEquals(RESULT_ID,p.getSourceId());
        assertEquals(SPECIES_ID,p.getSpeciesId());
        assertEquals(FILE_ID,p.getFileId());
        assertEquals("银杏",p.getSpeciesName());
        assertEquals("请专家确认识别结果：银杏",p.getTitle());
        assertTrue(p.getBackground().contains("ID-task-1"));
        assertTrue(p.getBackground().contains("银杏"));
        assertTrue(p.getBackground().contains("0.9231"));
        assertTrue(p.getBackground().contains("SIMULATED"));
        assertTrue(p.getBackground().contains("叶片与银杏一致"));
        assertTrue(p.getBackground().contains("非专家结论"));
        assertEquals(1,identifyReads);
        assertEquals(1,fileChecks);
    }

    // 3. IDENTIFY 正常创建：不把结果ID写进from_chat_msg_id，历史保留来源编号。
    @Test public void identifyCreatesWithoutWritingChatMessageId(){
        assertEquals(Long.valueOf(22),service.createFromSource("请确认银杏","植物","背景","IDENTIFY",RESULT_ID,SPECIES_ID,FILE_ID));
        assertNull(saved.getFromChatMsgId());
        assertEquals("请确认银杏",saved.getTitle());
        assertTrue(historyReason.contains("本人识别结果转专家"));
        assertTrue(historyReason.contains("结果ID=7"));
        assertTrue(historyReason.contains("物种ID=1"));
        assertTrue(historyReason.contains("文件ID=9"));
        assertEquals(1,writes);
        assertEquals(1,binds.size());
        assertEquals(Arrays.asList(FILE_ID,"QUESTION",22L,ACTOR),Arrays.asList(binds.get(0)));
    }

    // 4. 不存在的识别结果（含他人结果、已删除/任务未成功，SQL侧统一过滤为查不到）。
    @Test public void missingOrForeignIdentifyResultIs404WithoutWrite(){
        denied(404,()->service.prefill("IDENTIFY",999L,null,null,null));
        denied(404,()->service.createFromSource("标题","","","IDENTIFY",999L,SPECIES_ID,FILE_ID));
        assertEquals(0,writes);
        login(OTHER_USER);
        denied(404,()->service.createFromSource("标题","","","IDENTIFY",RESULT_ID,SPECIES_ID,FILE_ID));
        assertEquals(0,writes);
        assertEquals(0,binds.size());
    }

    // 5. speciesId 与识别结果不一致：拒绝且不落库。
    @Test public void mismatchedSpeciesIsRejected(){
        denied(422,()->service.prefill("IDENTIFY",RESULT_ID,2L,FILE_ID,null));
        denied(422,()->service.createFromSource("标题","","","IDENTIFY",RESULT_ID,2L,FILE_ID));
        assertEquals(0,writes);
    }

    // 6. fileId 与识别任务不一致：拒绝，不能拿他人文件洗白来源。
    @Test public void mismatchedFileIsRejected(){
        denied(422,()->service.prefill("IDENTIFY",RESULT_ID,SPECIES_ID,10L,null));
        denied(422,()->service.createFromSource("标题","","","IDENTIFY",RESULT_ID,SPECIES_ID,10L));
        assertEquals(0,writes);
    }

    // 7. 文件属主校验仍在：即使任务关联通过，文件不是本人也拒绝。
    @Test public void fileOwnershipIsRecheckedAfterAssociation(){
        fileOwned=false;
        denied(404,()->service.createFromSource("标题","","","IDENTIFY",RESULT_ID,SPECIES_ID,FILE_ID));
        assertEquals(0,writes);
        assertEquals(0,binds.size());
    }

    // 8. 无ASK权限：403且不读取来源。
    @Test public void askPermissionIsRequired(){
        askAllowed=false;
        denied(403,()->service.prefill("IDENTIFY",RESULT_ID,SPECIES_ID,FILE_ID,null));
        denied(403,()->service.createFromSource("标题","","","IDENTIFY",RESULT_ID,SPECIES_ID,FILE_ID));
        assertEquals(0,identifyReads);assertEquals(0,writes);
    }

    // 9. 非法sourceType及缺参：422。
    @Test public void illegalSourceTypeAndMissingPairAreRejected(){
        denied(422,()->service.prefill("OBSERVATION",RESULT_ID,SPECIES_ID,FILE_ID,null));
        denied(422,()->service.prefill("IDENTIFY",null,null,null,null));
        denied(422,()->service.createFromSource("标题","","","IDENTIFY",null,SPECIES_ID,FILE_ID));
        assertEquals(0,identifyReads);
    }

    // 10. 省略speciesId/fileId时采用服务端真实值，不能借此传入任意值。
    @Test public void omittedAssociationUsesServerTruth(){
        ExpertQuestionPrefill p=service.prefill("IDENTIFY",RESULT_ID,null,null,null);
        assertEquals(SPECIES_ID,p.getSpeciesId());
        assertEquals(FILE_ID,p.getFileId());
        assertEquals("银杏",p.getSpeciesName());
    }

    // 11. 重复提交保持既有契约：Service不新增唯一性，同一来源可再次创建；幂等由Controller表单令牌负责。
    @Test public void duplicateSubmissionKeepsExistingContract(){
        service.createFromSource("第一次","","","IDENTIFY",RESULT_ID,SPECIES_ID,FILE_ID);
        service.createFromSource("第二次","","","IDENTIFY",RESULT_ID,SPECIES_ID,FILE_ID);
        assertEquals(2,writes);
        assertEquals(2,binds.size());
        assertNull(saved.getFromChatMsgId());
    }
}
