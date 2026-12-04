package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.ExpertQuestionMapper;
import com.bjfu.senzhi.mapper.RoleMapper;
import com.bjfu.senzhi.service.impl.ExpertQuestionServiceImpl;
import org.junit.*;
import org.springframework.transaction.support.*;
import org.springframework.web.context.request.*;
import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.*;
import java.util.*;
import static org.junit.Assert.*;

public class ExpertQuestionServiceTest {
    private ExpertQuestionServiceImpl service;
    private ExpertQuestion question;
    private long user;
    private boolean enabled=true,dispatch=true,expertValid=true,writeWins=true;
    private boolean replyAllowed=true,closeAllowed=true,expertRole=true;
    private final List<String> locks=new ArrayList<>();
    private int histories,assignRounds,requestRounds,doneRounds,notices,total,offset;
    private final List<String> keys=new ArrayList<>();
    private final List<ExpertReply> replies=new ArrayList<>();
    private final List<ExpertQuestionSupplement> supplements=new ArrayList<>();
    @Before public void setup() throws Exception {
        service=new ExpertQuestionServiceImpl();login(3);
        inject("mapper",proxy(ExpertQuestionMapper.class,(p,m,a)->{
            switch(m.getName()){
                case "lockUser":return (Long)a[0];
                case "lockExpert":return expertValid && Long.valueOf(1).equals(a[0]) ? 1L:null;
                case "approved":return expertValid && Long.valueOf(1).equals(a[0]) ? 1:0;
                case "lock":locks.add("QUESTION");return question!=null && question.getId().equals(a[0])?question:null;
                case "find":return question!=null && question.getId().equals(a[0])?question:null;
                case "insert":question=(ExpertQuestion)a[0];question.setId(21L);question.setStatus("UNASSIGNED");return 1;
                case "transition":return writeWins?1:0;
                case "rounds":return "UNASSIGNED".equals(a[1])?assignRounds:"NEED_SUPPLEMENT".equals(a[1])?doneRounds:requestRounds;
                case "historyVersion":return (long)histories;
                case "insertReply":replies.add((ExpertReply)a[0]);return 1;
                case "insertSupplement":supplements.add((ExpertQuestionSupplement)a[0]);return 1;
                case "replies":return replies;
                case "supplements":return supplements;
                case "count":return total;
                case "page":offset=(Integer)a[3];return Collections.emptyList();
                case "candidates":return Collections.emptyList();
                default:throw new AssertionError(m);
            }
        }));
        inject("roles",proxy(RoleService.class,(p,m,a)->{
            if(m.getName().equals("hasAnyRole"))return ((Long)a[0])==2 || ((Long)a[0])==1;
            if(m.getName().equals("hasRole"))return "EXPERT".equals(a[1])?expertRole && Long.valueOf(1).equals(a[0]):"ADMIN".equals(a[1]) && Long.valueOf(2).equals(a[0]);
            if(m.getName().equals("hasFuncForUpdate"))locks.add("USER:"+a[0]+":"+a[1]);
            if(m.getName().equals("hasFunc") || m.getName().equals("hasFuncForUpdate")){
                if("EXPERT_REPLY".equals(a[1]))return replyAllowed && Long.valueOf(1).equals(a[0]);
                if("EXPERT_CLOSE".equals(a[1]))return closeAllowed && dispatch && Long.valueOf(2).equals(a[0]);
                return "ASK".equals(a[1]) || dispatch && Long.valueOf(2).equals(a[0]);
            }
            throw new AssertionError(m);
        }));
        inject("actorLocks",proxy(RoleMapper.class,(p,m,a)->{if(!m.getName().equals("lockUserRow"))throw new AssertionError(m);locks.add("USER:"+a[0]);return (Long)a[0];}));
        inject("history",proxy(BizHistoryService.class,(p,m,a)->{histories++;if("UNASSIGNED".equals(a[2]) && "ASSIGNED".equals(a[3]))assignRounds++;if("IN_PROGRESS".equals(a[2]) && "NEED_SUPPLEMENT".equals(a[3]))requestRounds++;if("NEED_SUPPLEMENT".equals(a[2]) && "IN_PROGRESS".equals(a[3]))doneRounds++;return null;}));
        inject("notifications",proxy(NotifyService.class,(p,m,a)->{assertEquals(6,a.length);notices++;keys.add((String)a[3]);return true;}));
    }
    private Object proxy(Class<?> type,InvocationHandler handler){return Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{type},handler);}
    private void inject(String name,Object value)throws Exception{Field f=service.getClass().getDeclaredField(name);f.setAccessible(true);f.set(service,value);}
    private void login(long id){user=id;HttpServletRequest request=(HttpServletRequest)proxy(HttpServletRequest.class,(p,m,a)->{if(!m.getName().equals("getAttribute"))return null;if(user==0)return null;SysUser u=new SysUser();u.setId(user);u.setStatus(enabled?"ENABLED":"DISABLED");return u;});RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));}
    private ExpertQuestion pending(){question=new ExpertQuestion();question.setId(21L);question.setAskerId(3L);question.setStatus("UNASSIGNED");return question;}
    private void denied(int code,Runnable action){try{action.run();fail();}catch(BizException e){assertEquals(code,e.getCode());}}
    private void commit(Runnable action){TransactionSynchronizationManager.initSynchronization();try{action.run();for(TransactionSynchronization s:TransactionSynchronizationManager.getSynchronizations())s.afterCommit();}finally{TransactionSynchronizationManager.clearSynchronization();}}
    @After public void close(){RequestContextHolder.resetRequestAttributes();if(TransactionSynchronizationManager.isSynchronizationActive())TransactionSynchronizationManager.clearSynchronization();}
    @Test public void noLoginAndDisabledAccountDenied(){user=0;denied(401,()->service.create("问题","",""));user=3;enabled=false;denied(403,()->service.create("问题","",""));assertEquals(0,histories);}
    @Test public void dispatchNeedsBackendPermission(){pending();denied(403,()->service.assign(21L,1L));login(2);dispatch=false;denied(403,()->service.assign(21L,1L));assertEquals(0,histories);}
    @Test public void inactiveExpertCannotBeAssigned(){pending();login(2);expertValid=false;denied(422,()->service.assign(21L,1L));assertEquals("UNASSIGNED",question.getStatus());}
    @Test public void onlyAssignedQualifiedExpertCanAccept(){pending().setStatus("ASSIGNED");question.setExpertId(1L);login(2);denied(403,()->service.accept(21L));login(1);expertValid=false;denied(403,()->service.accept(21L));assertEquals(0,histories);}
    @Test public void rejectAndReassignCreateDistinctStableKeys(){pending();login(2);commit(()->service.assign(21L,1L));login(1);service.reject(21L,"方向不符");assertNull(question.getExpertId());login(2);commit(()->service.assign(21L,1L));assertEquals(Arrays.asList("EXPERT_ASSIGN#21#A1","EXPERT_ASSIGN#21#A2"),keys);login(1);service.accept(21L);denied(409,()->service.accept(21L));assertEquals(2,notices);}
    @Test public void noticeWaitsForCommit(){pending();login(2);TransactionSynchronizationManager.initSynchronization();service.assign(21L,1L);assertEquals(0,notices);for(TransactionSynchronization s:TransactionSynchronizationManager.getSynchronizations())s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);assertEquals(0,notices);}
    @Test public void privateQuestionRequiresOwnerAssignedOrManager(){pending();login(4);denied(403,()->service.detail(21L));login(3);assertSame(question,service.detail(21L));denied(403,()->service.page("manage",null,null));denied(403,()->service.page("assigned",null,null));}
    @Test public void invalidFieldsAndFiltersRejected(){denied(422,()->service.create(" ","",""));denied(422,()->service.page("other",null,null));denied(422,()->service.page("mine","BAD",null));assertEquals(0,histories);}
    @Test public void pageClampsToLastPage(){total=21;PageResult<ExpertQuestion> p=service.page("mine",null,new PageQuery(Integer.MAX_VALUE,10));assertEquals(3,p.getPageNum());assertEquals(20,offset);}
    @Test public void failedConditionalUpdateDoesNotWriteHistory(){pending();login(2);writeWins=false;denied(409,()->service.assign(21L,1L));assertEquals(0,histories);assertEquals(0,notices);}
    @Test public void fullCycleUsesSeparateRoundKeysAndFinalNotifications(){
        pending();login(2);commit(()->service.assign(21L,1L));login(1);service.accept(21L);
        for(int n=0;n<2;n++){login(1);commit(()->service.requestSupplement(21L,"请补充说明"));login(3);commit(()->service.supplement(21L,"实际补充"));}
        login(1);commit(()->service.answer(21L,"正式答复"));login(2);commit(()->service.close(21L,"确认处理完成"));
        assertEquals("CLOSED",question.getStatus());assertEquals(3,replies.size());assertEquals(2,supplements.size());
        assertEquals(Arrays.asList("EXPERT_ASSIGN#21#A1","SUPPLEMENT#21#S1","SUPPLEMENT_DONE#21#S1","SUPPLEMENT#21#S2","SUPPLEMENT_DONE#21#S2","REPLY#21","EXPERT_CLOSE#21"),keys);
    }
    @Test public void administratorCannotSupplementAndWrongExpertCannotAnswer(){pending().setStatus("NEED_SUPPLEMENT");question.setExpertId(1L);login(2);denied(403,()->service.supplement(21L,"代补"));login(3);denied(403,()->service.answer(21L,"代答"));assertEquals(0,histories);}
    @Test public void closeRequiresAnsweredAndManagerReasonButOwnerNeedsNoReason(){pending().setStatus("IN_PROGRESS");login(2);denied(409,()->service.close(21L,"提前关闭"));question.setStatus("ANSWERED");denied(422,()->service.close(21L," "));login(4);denied(403,()->service.close(21L,"无权"));login(3);commit(()->service.close(21L,""));assertEquals("CLOSED",question.getStatus());assertEquals(0,notices);}
    @Test public void staleCommandCannotBecomeAnotherAssignmentRound(){pending();histories=1;login(2);commit(()->service.execute(21L,"ASSIGN",1L,null,1L));login(1);service.reject(21L,"拒收");login(2);denied(409,()->service.execute(21L,"ASSIGN",1L,null,1L));assertEquals(3,histories);commit(()->service.execute(21L,"ASSIGN",1L,null,3L));assertEquals("EXPERT_ASSIGN#21#A2",keys.get(1));}
    private void inProgress(){pending().setStatus("IN_PROGRESS");question.setExpertId(1L);login(1);}
    @Test public void answerAndRequestLockActorBeforeQuestionThroughExecute(){
        for(String action:Arrays.asList("ANSWER","REQUEST")){
            inProgress();locks.clear();long version=histories;
            commit(()->service.execute(21L,action,null,"内容",version));
            assertEquals("USER:1:EXPERT_REPLY",locks.get(0));assertEquals("QUESTION",locks.get(1));
        }
    }
    @Test public void directAnswerAndRequestAlsoLockActorFirst(){
        inProgress();commit(()->service.answer(21L,"答复"));assertEquals(Arrays.asList("USER:1:EXPERT_REPLY","QUESTION"),locks);
        inProgress();locks.clear();commit(()->service.requestSupplement(21L,"补充"));assertEquals(Arrays.asList("USER:1:EXPERT_REPLY","QUESTION"),locks);
    }
    @Test public void revokedReplyPermissionDeniedBeforeQuestionLock(){
        inProgress();replyAllowed=false;denied(403,()->service.execute(21L,"ANSWER",null,"答复",0L));
        assertEquals(Collections.singletonList("USER:1:EXPERT_REPLY"),locks);assertTrue(replies.isEmpty());assertEquals(0,histories);
    }
    @Test public void ownerCloseUsesPureLockWithoutExpertPermission(){
        pending().setStatus("ANSWERED");replyAllowed=false;closeAllowed=false;locks.clear();
        commit(()->service.execute(21L,"CLOSE",null,"",0L));
        assertEquals(Arrays.asList("USER:3","QUESTION","USER:3","QUESTION"),locks);assertEquals("CLOSED",question.getStatus());
    }
    @Test public void managerCloseUsesClosePermissionAndLocksUserFirst(){
        pending().setStatus("ANSWERED");login(2);replyAllowed=false;
        commit(()->service.execute(21L,"CLOSE",null,"管理员关闭",0L));
        assertEquals("USER:2",locks.get(0));assertEquals("QUESTION",locks.get(1));
        assertTrue(locks.contains("USER:2:EXPERT_CLOSE"));assertFalse(locks.contains("USER:2:EXPERT_REPLY"));
    }
    @Test public void managerWithoutClosePermissionAndUnrelatedUserRemainDenied(){
        pending().setStatus("ANSWERED");login(2);closeAllowed=false;denied(403,()->service.close(21L,"关闭"));
        login(4);denied(403,()->service.execute(21L,"CLOSE",null,"关闭",0L));assertEquals("ANSWERED",question.getStatus());assertEquals(0,histories);
    }
    @Test public void expertRoleAndCertificationStillRequiredAfterLockedPermissionCheck(){
        inProgress();expertRole=false;denied(403,()->service.answer(21L,"答复"));
        expertRole=true;expertValid=false;denied(403,()->service.requestSupplement(21L,"补充"));assertTrue(replies.isEmpty());assertEquals(0,histories);
    }
}
