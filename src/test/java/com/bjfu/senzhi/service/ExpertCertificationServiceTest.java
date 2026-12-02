package com.bjfu.senzhi.service;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.ExpertProfileMapper;
import com.bjfu.senzhi.service.impl.ExpertCertificationServiceImpl;
import org.junit.*;
import org.springframework.transaction.support.*;
import org.springframework.web.context.request.*;
import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.*;
import java.util.*;
import static org.junit.Assert.*;

public class ExpertCertificationServiceTest {
    private ExpertCertificationServiceImpl service;
    private Store store;
    private SysUser actor;
    private boolean admin, permission, notifyThrows, notifyResult;
    private int grants, histories, notices;
    private final List<String> noticeTypes=new ArrayList<>(), noticeTitles=new ArrayList<>(), noticeKeys=new ArrayList<>();
    private final List<Long> noticeIds=new ArrayList<>();
    @Before public void setup() throws Exception {
        store=new Store();actor=new SysUser();actor.setId(3L);actor.setStatus("ENABLED");permission=true;notifyResult=true;
        HttpServletRequest req=(HttpServletRequest)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{HttpServletRequest.class},(proxy,method,args)->"getAttribute".equals(method.getName()) ? actor : null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
        service=new ExpertCertificationServiceImpl();inject("profileMapper",store);
        inject("roleService",Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{RoleService.class},(proxy,method,args)->{
            if(method.getName().equals("hasAnyRole"))return admin;
            if(method.getName().equals("hasFunc"))return permission;
            if(method.getName().equals("hasRole"))return admin && "ADMIN".equals(args[1]);
            if(method.getName().equals("grant")){ grants++;assertEquals("EXPERT",args[1]);assertEquals(actor.getId(),args[2]);return null; }
            return null;
        }));
        inject("historyService",Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{BizHistoryService.class},(proxy,method,args)->{histories++;if("PENDING".equals(args[2]))store.auditRounds++;return null;}));
        inject("notifyService",Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{NotifyService.class},(proxy,method,args)->{assertEquals(6,args.length);notices++;noticeTypes.add((String)args[1]);noticeIds.add((Long)args[2]);noticeKeys.add((String)args[3]);noticeTitles.add((String)args[4]);if(notifyThrows)throw new IllegalStateException("notify failure");return notifyResult;}));
    }
    @After public void cleanup() { RequestContextHolder.resetRequestAttributes();if(TransactionSynchronizationManager.isSynchronizationActive())TransactionSynchronizationManager.clearSynchronization(); }
    private void inject(String name,Object value)throws Exception{Field f=service.getClass().getDeclaredField(name);f.setAccessible(true);f.set(service,value);}
    private void rejected(int code,Runnable action){try{action.run();fail();}catch(BizException e){assertEquals(code,e.getCode());}}
    private ExpertProfile pending(){ExpertProfile p=new ExpertProfile();p.setId(9L);p.setUserId(8L);p.setCertStatus("PENDING");store.profile=p;return p;}
    private void commitCallbacks(){for(TransactionSynchronization s:TransactionSynchronizationManager.getSynchronizations())s.afterCommit();}
    @Test public void noLoginNeverReachesProfile(){actor=null;rejected(401,()->service.apply("植物",""));assertEquals(0,store.writes);}
    @Test public void ordinaryUserCannotAudit(){pending();rejected(403,()->service.audit(9L,"APPROVED",""));assertEquals(0,store.writes);}
    @Test public void administratorWithoutPermissionCannotAudit(){admin=true;permission=false;pending();rejected(403,()->service.page(null,null));}
    @Test public void firstApplyUsesLoginUserAndRecordsHistory(){assertEquals(Long.valueOf(9),service.apply(" 植物 ","简介"));assertEquals(Long.valueOf(3),store.profile.getUserId());assertEquals("植物",store.profile.getDirection());assertEquals(1,histories);assertEquals(0,grants);}
    @Test public void onlyRejectedCanResubmitSameId(){ExpertProfile p=pending();p.setCertStatus("REJECTED");p.setAuditTime(new Date(123));assertEquals(Long.valueOf(9),service.apply("鸟类","简介"));assertEquals(1,store.writes);assertEquals(123,store.profile.getAuditTime().getTime());}
    @Test public void pendingApprovedRevokedCannotApply(){for(String state:Arrays.asList("PENDING","APPROVED","REVOKED")){pending().setCertStatus(state);rejected(409,()->service.apply("植物",""));}assertEquals(0,store.writes);}
    @Test public void fieldLimitsBeforeWrite(){rejected(422,()->service.apply(" ",""));rejected(422,()->service.apply(String.join("",Collections.nCopies(51,"x")),""));assertEquals(0,store.writes);}
    @Test public void selfAuditDenied(){admin=true;pending().setUserId(3L);rejected(403,()->service.audit(9L,"APPROVED",""));assertEquals(0,grants);}
    @Test public void approvalGrantsRoleAndNotifiesAfterCommitOnly(){admin=true;pending();TransactionSynchronizationManager.initSynchronization();service.audit(9L,"APPROVED","");assertEquals(1,grants);assertEquals(1,histories);assertEquals(0,notices);commitCallbacks();assertEquals(1,notices);assertEquals(Collections.singletonList(NotifyService.BIZ_EXPERT_AUDIT),noticeTypes);assertEquals(Long.valueOf(9),noticeIds.get(0));assertTrue(noticeTitles.get(0).contains("首次审核"));}
    @Test public void notificationFalseAndProxyExceptionDoNotFailCommittedCallback(){admin=true;pending();notifyResult=false;TransactionSynchronizationManager.initSynchronization();service.audit(9L,"APPROVED","");commitCallbacks();notifyThrows=true;commitCallbacks();assertEquals(2,notices);assertEquals(1,grants);}
    @Test public void rejectionNeedsReasonAndNeverGrants(){admin=true;pending();rejected(422,()->service.audit(9L,"REJECTED"," "));TransactionSynchronizationManager.initSynchronization();service.audit(9L,"REJECTED","缺少说明");assertEquals(0,grants);assertEquals(1,histories);}
    @Test public void laterReviewSchedulesReauditNotification(){
        admin=true;store.auditRounds=1;pending().setAuditTime(new Date());TransactionSynchronizationManager.initSynchronization();
        service.audit(9L,"APPROVED","");assertEquals(1,grants);assertEquals(0,notices);commitCallbacks();
        assertEquals(Collections.singletonList(NotifyService.BIZ_EXPERT_AUDIT),noticeTypes);assertEquals(Long.valueOf(9),noticeIds.get(0));assertTrue(noticeTitles.get(0).contains("重审"));assertEquals("EXPERT_AUDIT#9#R2",noticeKeys.get(0));
    }
    @Test public void rollbackCompletionDoesNotRunNotification(){
        admin=true;pending();TransactionSynchronizationManager.initSynchronization();service.audit(9L,"REJECTED","缺少说明");
        for(TransactionSynchronization sync:TransactionSynchronizationManager.getSynchronizations())sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
        assertEquals(0,notices);
    }
    @Test public void multipleReauditsUseStableHistoryRoundsIncludingFinalApproval(){
        admin=true;
        for(int round=1;round<=3;round++){
            pending(); // 故意不依赖auditTime；轮次来自审核历史，非申请/重提历史。
            TransactionSynchronizationManager.initSynchronization();service.audit(9L,round==3 ? "APPROVED" : "REJECTED","补充材料");commitCallbacks();
            assertEquals("EXPERT_AUDIT#9#R"+round,noticeKeys.get(round-1));
            rejected(409,()->service.audit(9L,"APPROVED",""));
            TransactionSynchronizationManager.clearSynchronization();
        }
        assertEquals(3,notices);assertEquals(3,new HashSet<>(noticeKeys).size());assertEquals(1,grants);
        assertEquals(Arrays.asList(NotifyService.BIZ_EXPERT_AUDIT,NotifyService.BIZ_EXPERT_AUDIT,NotifyService.BIZ_EXPERT_AUDIT),noticeTypes);
    }
    @Test public void duplicateReviewAndOtherDecisionsDenied(){admin=true;pending().setCertStatus("APPROVED");rejected(409,()->service.audit(9L,"APPROVED",""));rejected(422,()->service.audit(9L,"REVOKED","原因"));assertEquals(0,store.writes);}
    @Test public void pageClampsAndRejectsUnknownState(){admin=true;store.total=21;PageResult<ExpertProfileRow> page=service.page("PENDING",new PageQuery(Integer.MAX_VALUE,10));assertEquals(3,page.getPageNum());assertEquals(20,store.offset);rejected(422,()->service.page("UNKNOWN",null));}
    @Test public void invalidOrUnavailableTargetCannotAudit(){admin=true;rejected(404,()->service.audit(999L,"APPROVED",""));pending();store.active=false;rejected(404,()->service.audit(9L,"APPROVED",""));assertEquals(0,grants);}
    private static class Store implements ExpertProfileMapper {
        ExpertProfile profile;int writes,total,offset,auditRounds;boolean active=true;
        public Long lockActiveUser(Long id){return active?id:null;}
        public ExpertProfile findMine(Long id){return profile;}
        public ExpertProfile findActive(Long id){return profile;}
        public ExpertProfile lockProfile(Long id){return profile;}
        public int insert(ExpertProfile p){writes++;p.setId(9L);p.setCertStatus("PENDING");profile=p;return 1;}
        public int resubmit(Long id,String d,String i){writes++;profile.setCertStatus("PENDING");return 1;}
        public int count(String status){return total;}
        public List<ExpertProfileRow> page(String status,int from,int limit){offset=from;return Collections.emptyList();}
        public int audit(Long id,String state,Long operator,String opinion){writes++;profile.setCertStatus(state);return 1;}
        public int countAuditRounds(Long id){return auditRounds;}
    }
}
