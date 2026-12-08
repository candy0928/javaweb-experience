package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.ExpertQuestionPrefill;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.*;
import com.bjfu.senzhi.service.impl.ExpertQuestionServiceImpl;
import com.bjfu.senzhi.service.identify.IdentifyFileService;
import com.bjfu.senzhi.service.qa.StaticSpeciesCards;
import org.junit.*;
import org.springframework.web.context.request.*;
import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.*;
import java.util.*;
import static org.junit.Assert.*;

public class ExpertQuestionPrefillTest {
    private ExpertQuestionServiceImpl service;
    private boolean visible=true,allowed=true;
    private int locks,reads,fileChecks,writes;
    private final List<Object[]> binds=new ArrayList<Object[]>();
    private ExpertQuestion saved;
    private Object proxy(Class<?> type,InvocationHandler h){return Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{type},h);}
    private void field(String name,Object value)throws Exception{Field f=service.getClass().getDeclaredField(name);f.setAccessible(true);f.set(service,value);}
    @Before public void setup()throws Exception{
        service=new ExpertQuestionServiceImpl();
        SysUser actor=new SysUser();actor.setId(3L);actor.setStatus("ENABLED");
        HttpServletRequest request=(HttpServletRequest)proxy(HttpServletRequest.class,(p,m,a)->m.getName().equals("getAttribute")?actor:null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        field("roles",proxy(RoleService.class,(p,m,a)->m.getName().equals("hasFunc")?allowed:false));
        field("sourceMessages",proxy(ChatMessageMapper.class,(p,m,a)->{
            if(m.getName().equals("questionBeforeBot")){
                if(Long.valueOf(12).equals(a[0]))return "如何辨认银杏？";
                if(Long.valueOf(14).equals(a[0]))return "第二问？";
                return null;
            }
            if(m.getName().equals("lockOwnedBot"))locks++;else reads++;
            assertEquals(Long.valueOf(3),(Long)a[1]);
            if(!visible || (!Long.valueOf(12).equals(a[0]) && !Long.valueOf(14).equals(a[0])))return null;
            ChatMessage bot=new ChatMessage();bot.setId((Long)a[0]);bot.setMsgType("BOT");
            bot.setContent(Long.valueOf(14).equals(a[0])?"第二条模拟回答":"这是模拟回答");return bot;
        }));
        field("speciesCards",new StaticSpeciesCards());
        field("files",proxy(IdentifyFileService.class,(p,m,a)->{
            if("metadataMine".equals(m.getName())){
                assertEquals(Long.valueOf(3),a[0]);fileChecks++;
                if(!Long.valueOf(9).equals(a[1]))throw new BizException(404,"文件不存在或无权访问");
                return null;
            }
            if("bind".equals(m.getName())){binds.add(a);return 1L;}
            throw new AssertionError(m.getName());
        }));
        field("mapper",proxy(ExpertQuestionMapper.class,(p,m,a)->{
            if(m.getName().equals("lockUser"))return 3L;
            if(m.getName().equals("insert")){writes++;saved=(ExpertQuestion)a[0];saved.setId(22L);return 1;}
            throw new AssertionError(m);
        }));
        field("history",proxy(BizHistoryService.class,(p,m,a)->null));
    }
    @After public void close(){RequestContextHolder.resetRequestAttributes();}
    private void denied(int code,Runnable action){try{action.run();fail();}catch(BizException e){assertEquals(code,e.getCode());}}
    @Test public void allParametersOptional(){ExpertQuestionPrefill p=service.prefill(null,null,null,null,null);assertEquals("",p.getTitle());assertNull(p.getSourceId());assertEquals(0,reads);}
    @Test public void ownBotPrefillsFromServerAndCanOverrideTitle(){ExpertQuestionPrefill p=service.prefill("CHAT_MESSAGE",12L,1L,9L,"自定标题");assertEquals("自定标题",p.getTitle());assertTrue(p.getBackground().contains("如何辨认银杏"));assertTrue(p.getBackground().contains("模拟回答"));assertEquals("银杏",p.getSpeciesName());assertEquals(1,fileChecks);assertEquals(0,locks);}
    @Test public void unknownTypeIsNeverDefaulted(){denied(422,()->service.prefill("OTHER",12L,null,null,null));assertEquals(0,reads);}
    @Test public void missingSourcePairIsRejected(){denied(422,()->service.prefill(null,12L,null,null,null));denied(422,()->service.prefill("CHAT_MESSAGE",null,null,null,null));}
    @Test public void missingOrOtherBotIs404(){denied(404,()->service.prefill("CHAT_MESSAGE",13L,null,null,null));visible=false;denied(404,()->service.prefill("CHAT_MESSAGE",12L,null,null,null));}
    @Test public void postRechecksAndLocksAfterGet(){service.prefill("CHAT_MESSAGE",12L,null,null,null);visible=false;denied(404,()->service.createFromSource("标题","","","CHAT_MESSAGE",12L,null,null));assertEquals(1,locks);assertEquals(0,writes);}
    @Test public void directPostStoresSourceAndEdits(){assertEquals(Long.valueOf(22),service.createFromSource("修改后","方向","修改背景","CHAT_MESSAGE",12L,null,null));assertEquals(Long.valueOf(12),saved.getFromChatMsgId());assertEquals("修改背景",saved.getBackground());assertEquals(1,locks);}
    @Test public void legacyCreateHasNoSource(){service.create("旧提问","","背景");assertNull(saved.getFromChatMsgId());assertEquals(0,locks);}
    /** 多轮会话：每条 BOT 用自己的消息 ID 预填，服务端只取该 BOT 之前最近的一条 USER。 */
    @Test public void multiTurnEachBotPrefillsItsOwnQuestion(){
        ExpertQuestionPrefill second=service.prefill("CHAT_MESSAGE",14L,null,null,null);
        assertEquals("第二问？",second.getTitle());
        assertTrue(second.getBackground().contains("第二问"));
        assertFalse(second.getBackground().contains("如何辨认银杏"));
        assertEquals(Long.valueOf(22),service.createFromSource("第二问标题","","","CHAT_MESSAGE",14L,null,null));
        assertEquals(Long.valueOf(14),saved.getFromChatMsgId());
    }
    @Test public void onlyOwnerFileMetadataIsUsedOnGetAndPost(){service.prefill(null,null,null,9L,null);service.createFromSource("标题","","",null,null,null,9L);assertEquals(2,fileChecks);assertEquals(1,binds.size());assertEquals(Arrays.asList(9L,"QUESTION",22L,3L),Arrays.asList(binds.get(0)));denied(404,()->service.prefill(null,null,null,10L,null));}
    @Test public void unknownSpeciesDoesNotInventName(){assertNull(service.prefill(null,null,999999L,null,null).getSpeciesName());assertEquals("银杏",new StaticSpeciesCards().name(1L));}
    @Test public void invalidIdsAndTitleRejected(){denied(422,()->service.prefill("CHAT_MESSAGE",-1L,null,null,null));denied(422,()->service.prefill(null,null,-1L,null,null));denied(422,()->service.prefill(null,null,null,0L,null));denied(422,()->service.prefill(null,null,null,null,new String(new char[201]).replace('\0','x')));}
    @Test public void askPermissionAndLoginRequired(){allowed=false;denied(403,()->service.prefill(null,null,null,null,null));RequestContextHolder.resetRequestAttributes();denied(401,()->service.prefill(null,null,null,null,null));}
    @Test public void canAskFollowsServerPermission(){assertTrue(service.canAsk());allowed=false;assertFalse(service.canAsk());}
}
