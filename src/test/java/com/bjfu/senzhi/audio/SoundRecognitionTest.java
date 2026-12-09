package com.bjfu.senzhi.audio;

import com.bjfu.senzhi.controller.audio.SoundController;
import com.bjfu.senzhi.dto.audio.SoundTaskView;
import com.bjfu.senzhi.dto.identify.IdentifyTaskDetail;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.entity.identify.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.service.audio.SoundRecognitionService;
import com.bjfu.senzhi.service.identify.*;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.*;
import javax.servlet.http.*;
import org.junit.*;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.context.request.*;
import static org.junit.Assert.*;

/** 编排与Controller安全边界测试；持久化和真实事务另做浏览器+MySQL联调。 */
public class SoundRecognitionTest {
    SoundRecognitionService service; SoundController controller;
    FileInfo file; IdentifyTask task; IdentifyResult result;
    boolean permission = true, askPermission = true, foreignFile, failSave;
    int creations, failures; String type, media, source; Long species; BigDecimal score;
    HttpServletRequest request; final Map<String,Object> session = new HashMap<>();
    @Before public void setup() {
        file = new FileInfo(); file.setId(12L); file.setMediaType("AUDIO"); file.setFileType("audio/wav"); file.setFileSize(100L); file.setOriginalName("test.wav");
        task = new IdentifyTask(); task.id=8L; task.fileId=12L; task.taskType="SOUND_ID"; task.mediaType="AUDIO"; task.callMode="SIMULATED"; task.status="PENDING";
        RoleService roles = proxy(RoleService.class, (name,args) -> "hasFunc".equals(name) && permission && (!"ASK".equals(args[1]) || askPermission));
        IdentifyFileService files = proxy(IdentifyFileService.class, (name,args) -> {
            if (foreignFile) throw new BizException(404,"文件不可见");
            assertEquals(Long.valueOf(7),args[0]); return file;
        });
        IdentifyTaskService tasks = proxy(IdentifyTaskService.class, (name,args) -> {
            if ("createTask".equals(name)) { creations++;type=(String)args[0];media=(String)args[1];return task.id; }
            if ("markProcessing".equals(name)) {task.status="PROCESSING";return null;}
            if ("saveResult".equals(name)) {
                if (failSave) throw new BizException(500,"测试保存失败");
                species=(Long)args[1];score=(BigDecimal)args[2];source=(String)args[3];
                result=new IdentifyResult();result.id=9L;result.speciesId=species;result.score=score;result.resultSource=source;task.status="SUCCESS";return result.id;
            }
            if ("markFailed".equals(name)) {failures++;task.status="FAILED";return null;}
            if ("detailMine".equals(name)) return new IdentifyTaskDetail(task,result==null?Collections.emptyList():Collections.singletonList(result));
            throw new UnsupportedOperationException(name);
        });
        service = new SoundRecognitionService(tasks,files,roles); controller = new SoundController(service);
        SysUser user = new SysUser();user.setId(7L);
        HttpSession httpSession=proxy(HttpSession.class,(name,args)->{
            if ("getAttribute".equals(name)) return session.get(args[0]);
            if ("setAttribute".equals(name)) {session.put((String)args[0],args[1]);return null;}
            return null;
        });
        request=proxy(HttpServletRequest.class,(name,args)->{
            if ("getAttribute".equals(name)) return "loginUser".equals(args[0])?user:null;
            if ("getSession".equals(name)) return httpSession;
            return null;
        });
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
    @After public void clean() { RequestContextHolder.resetRequestAttributes(); }
    interface Call { Object invoke(String method, Object[] args); }
    @SuppressWarnings("unchecked") <T> T proxy(Class<T> type, Call call) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(),new Class[]{type},(object,method,args)->call.invoke(method.getName(),args));
    }
    void rejected(int code,Runnable work) {try{work.run();fail("Expected rejection");}catch(BizException failure){assertEquals(code,failure.getCode());}}
    ExtendedModelMap form(){ExtendedModelMap model=new ExtendedModelMap();controller.newTask(null,request,model);return model;}
    @Test public void loginRequired(){RequestContextHolder.resetRequestAttributes();rejected(401,()->service.createAndRecognize(12L));assertEquals(0,creations);}
    @Test public void identifyPermissionRequired(){permission=false;rejected(403,()->service.createAndRecognize(12L));assertEquals(0,creations);}
    @Test public void fileRequired(){rejected(422,()->service.createAndRecognize(null));rejected(422,()->service.createAndRecognize(0L));}
    @Test public void foreignFileRejectedBeforeTaskCreation(){foreignFile=true;rejected(404,()->service.createAndRecognize(12L));assertEquals(0,creations);}
    @Test public void imageCannotBecomeSoundTask(){file.setMediaType("IMAGE");rejected(415,()->service.createAndRecognize(12L));assertEquals(0,creations);}
    @Test public void unsupportedMimeRejected(){file.setFileType("text/html");rejected(415,()->service.createAndRecognize(12L));}
    @Test public void zeroAndOversizedFilesRejected(){file.setFileSize(0L);rejected(422,()->service.createAndRecognize(12L));file.setFileSize(AudioUploadValidator.MAX_BYTES+1);rejected(413,()->service.createAndRecognize(12L));}
    @Test public void exactAudioLimitAllowed(){file.setFileSize(AudioUploadValidator.MAX_BYTES);assertEquals(Long.valueOf(8),service.createAndRecognize(12L));}
    @Test public void createsFixedSoundAudioAndSimulatedUnknownResult(){service.createAndRecognize(12L);assertEquals("SOUND_ID",type);assertEquals("AUDIO",media);assertEquals("SIMULATED",source);assertNull(species);assertEquals(new BigDecimal("0.8500"),score);assertEquals("SUCCESS",task.status);}
    @Test public void savedConfidenceIsReturnedToResultPage(){service.createAndRecognize(12L);SoundTaskView view=service.detail(8L);assertEquals(new BigDecimal("0.8500"),view.getConfidence());assertTrue(view.isSimulated());assertNull(view.getSpeciesId());}
    @Test public void historicalZeroConfidenceIsPreserved(){service.createAndRecognize(12L);result.score=BigDecimal.ZERO;assertEquals(BigDecimal.ZERO,service.detail(8L).getConfidence());}
    @Test public void missingConfidenceRemainsAbsent(){service.createAndRecognize(12L);result.score=null;assertNull(service.detail(8L).getConfidence());}
    @Test public void knownAudioSavesSpeciesAndReturnsItsNameToResultPage()throws Exception {
        com.bjfu.senzhi.entity.Species bird=new com.bjfu.senzhi.entity.Species();bird.setId(727L);bird.setNameCn("大山雀");bird.setNameLatin("Parus minor");bird.setCategory("ANIMAL");bird.setAuditStatus("APPROVED");bird.setDeleted(0);
        SpeciesService speciesService=proxy(SpeciesService.class,(name,args)->"page".equals(name)?com.bjfu.senzhi.dto.PageResult.of(1,(com.bjfu.senzhi.dto.PageQuery)args[3],Collections.singletonList(bird)):bird);
        java.lang.reflect.Field demo=SoundRecognitionService.class.getDeclaredField("demo");demo.setAccessible(true);demo.set(service,new com.bjfu.senzhi.service.audio.SoundDemoSpecies(speciesService));
        file.setFileType("audio/mpeg");file.setSha256("a47128ec80bf1a66d2463a305d8bb997ed1e22e7cb50543843bbb0a8e22a55f1");
        service.createAndRecognize(12L);assertEquals(Long.valueOf(727),species);assertEquals("SIMULATED",source);
        SoundTaskView view=service.detail(8L);assertTrue(view.isHasSpecies());assertEquals("大山雀",view.getSpeciesName());assertEquals("Parus minor",view.getScientificName());assertEquals(new BigDecimal("0.8500"),view.getConfidence());
        ExtendedModelMap model=new ExtendedModelMap();assertEquals("audio/task_result",controller.result(8L,model));assertEquals(true,model.get("canSaveSoundObservation"));assertEquals(true,model.get("canAskSoundExpert"));
    }
    @Test public void unknownSpeciesCanAskExpertButCannotTransferObservation(){service.createAndRecognize(12L);SoundTaskView view=service.detail(8L);assertFalse(service.canSaveObservation(view));assertTrue(service.canAskExpert(view));}
    @Test public void missingAskPermissionDisablesExpertActionWithoutBlockingResult(){service.createAndRecognize(12L);askPermission=false;ExtendedModelMap model=new ExtendedModelMap();assertEquals("audio/task_result",controller.result(8L,model));assertEquals(false,model.get("canAskSoundExpert"));}
    @Test public void unfinishedOrFailedTaskCannotStartFollowupActions(){assertFalse(service.canSaveObservation(service.detail(8L)));assertFalse(service.canAskExpert(service.detail(8L)));failSave=true;service.createAndRecognize(12L);assertFalse(service.canSaveObservation(service.detail(8L)));assertFalse(service.canAskExpert(service.detail(8L)));}
    @Test public void saveFailureUsesOwnerFailureService(){failSave=true;assertEquals(Long.valueOf(8),service.createAndRecognize(12L));assertEquals(1,failures);assertEquals("FAILED",task.status);assertNull(result);}
    @Test public void presetFailureSampleSavesFailedTaskAndCannotStartFollowupActions()throws Exception {
        SpeciesService unavailable=proxy(SpeciesService.class,(name,args)->{throw new AssertionError("失败样例不应查询物种");});
        java.lang.reflect.Field demo=SoundRecognitionService.class.getDeclaredField("demo");demo.setAccessible(true);demo.set(service,new com.bjfu.senzhi.service.audio.SoundDemoSpecies(unavailable));
        file.setSha256("55818331141d97a3ae7187c210720d451e6feeec524d844cc67b2034f997ac04");
        assertEquals(Long.valueOf(8),service.createAndRecognize(12L));assertEquals(1,creations);assertEquals(1,failures);assertNull(result);
        ExtendedModelMap model=new ExtendedModelMap();assertEquals("audio/task_result",controller.result(8L,model));
        assertEquals("FAILED",((SoundTaskView)model.get("sound")).getStatus());assertEquals(false,model.get("canSaveSoundObservation"));assertEquals(false,model.get("canAskSoundExpert"));
    }
    @Test public void imageTaskNotExposedAsAudioDetail(){task.taskType="ANIMAL_ID";rejected(404,()->service.detail(8L));}
    @Test public void safeViewProvidesBeanPropertiesAndStatusDict(){service.createAndRecognize(12L);SoundTaskView view=service.detail(8L);assertTrue(view.isSimulated());assertEquals("模拟结果",view.getSourceLabel());assertEquals("成功",view.getStatusLabel());assertEquals("/api/file/12/content",view.getFile().getUrl());assertEquals(Long.valueOf(9),view.getResultId());}
    @Test public void missingCsrfCannotCreateTask(){ExtendedModelMap model=form();rejected(403,()->controller.create(12L,null,(String)model.get("submissionToken"),request));assertEquals(0,creations);}
    @Test public void sameSubmissionTokenCannotCreateTwice(){ExtendedModelMap model=form();String csrf=(String)model.get("audioCsrf"),nonce=(String)model.get("submissionToken");assertEquals("redirect:/audio/task/8",controller.create(12L,csrf,nonce,request));rejected(409,()->controller.create(12L,csrf,nonce,request));assertEquals(1,creations);}
    @Test public void separateTabsKeepTheirSubmissionTokens(){ExtendedModelMap one=form(),two=form();assertNotEquals(one.get("submissionToken"),two.get("submissionToken"));controller.create(12L,(String)one.get("audioCsrf"),(String)one.get("submissionToken"),request);controller.create(12L,(String)two.get("audioCsrf"),(String)two.get("submissionToken"),request);assertEquals(2,creations);}
}
