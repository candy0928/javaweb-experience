package com.bjfu.senzhi.service.identify;
import com.bjfu.senzhi.service.org.OrgService;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.*;
import com.bjfu.senzhi.entity.identify.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.identify.IdentifyPageMapper;
import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.util.*;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.*;
import java.util.*;import java.math.BigDecimal;
/** 仅页面编排；不重复实现上传/任务持久化，不查询物种表，不包围底层事务。 */
@Service
public class IdentifyPageService {
 // 固定示例值，不衡量模型能力；仅在原始样本SHA及正式物种校验同时通过后使用。
 public static final BigDecimal SIMULATED_SPECIES_SCORE = new BigDecimal("0.9500");
 private static final Logger log=LoggerFactory.getLogger(IdentifyPageService.class);
 public static final List<String> IMAGE_TYPES=Collections.unmodifiableList(Arrays.asList("ANIMAL_ID","PLANT_ID","INDIVIDUAL_MATCH","UAV_COUNT"));
 @Autowired(required=false) private IdentifyDemoSpecies demo;
 @Autowired(required=false) private IdentifySpecialService special;
 @Autowired(required=false) private IndividualService individuals;
 @Autowired(required=false) private com.bjfu.senzhi.service.org.OrgService organizations;
 @Autowired(required=false) private IdentifySearchService search;
 private final IdentifyTaskService tasks;private final IdentifyFileService files;private final RoleService roles;private final IdentifyPageMapper reviews;
 @Autowired public IdentifyPageService(IdentifyTaskService tasks,IdentifyFileService files,RoleService roles,IdentifyPageMapper reviews){this.tasks=tasks;this.files=files;this.roles=roles;this.reviews=reviews;}
 public Long requireActor(){Long id=CurrentUser.id();if(id==null||id<1)throw new BizException(401,"请先登录");if(!roles.hasFunc(id,"IDENTIFY"))throw new BizException(403,"没有识别权限");return id;}
 public void validateType(String type){if(!IMAGE_TYPES.contains(type))throw new BizException(422,"图片任务类型无效");}
 public FileView image(Long id){Long actor=requireActor();FileInfo f=files.metadataMine(actor,id);if(!"IMAGE".equals(f.getMediaType()))throw new BizException(415,"请选择本人上传的JPG、JPEG或PNG图片");return new FileView(f);}
 public Long createWithReference(String type,Long file,Long individual,Long reference){if("INDIVIDUAL_MATCH".equals(type)){requireActor();image(file);if(special==null)throw new BizException(503,"比对适配未就绪");return special.createComparison(file,individual,reference);}return create(type,file);}
 public Long create(String type,Long fileId){
  requireActor();validateType(type);image(fileId);
  Long id=tasks.createTask(type,"IMAGE",fileId);
  // 两类专属结果写入能力尚未交付，保存真实待处理任务，不捏造个体结论/计数。
  if("INDIVIDUAL_MATCH".equals(type))return id;
  if("UAV_COUNT".equals(type)){try{if(special!=null)special.recognizeCount(id);}catch(RuntimeException failed){log.warn("计数任务未完成 taskId={}",id);try{tasks.markFailed(id);}catch(RuntimeException stateFailure){log.warn("计数任务状态需要核对 taskId={}",id);}}return id;}
  try{
   tasks.markProcessing(id);
   // 没有成员4正式查询能力与可靠演示映射时只保存待鉴定。0是存储占位，不是模型置信度。
   com.bjfu.senzhi.entity.Species matched=demo==null?null:demo.match(files.metadataMine(CurrentUser.id(),fileId),type);
   tasks.saveResult(id,matched==null?null:matched.getId(),matched==null?BigDecimal.ZERO:SIMULATED_SPECIES_SCORE,"SIMULATED");
  }catch(RuntimeException failure){
   log.warn("图片模拟任务未完成 taskId={}",id);
   try{tasks.markFailed(id);}catch(RuntimeException stateFailure){log.warn("图片任务状态需要核对 taskId={}",id);}
  }
  return id;
 }
 public PageResult<Map<String,Object>> history(PageQuery page){return history(page,null,(String)null);}
 public PageResult<Map<String,Object>> history(PageQuery page,String keyword){return history(page,keyword,(String)null);}
 public PageResult<Map<String,Object>> history(PageQuery page,String keyword,String mediaType){
  requireActor();PageResult<IdentifyTask> input=search==null?tasks.pageMine(page):search.tasks(page==null?new PageQuery():page,keyword,mediaType);List<Map<String,Object>> list=new ArrayList<>();
  for(IdentifyTask t:input.getList())list.add(task(t));return new PageResult<>(input.getTotal(),input.getPageNum(),input.getPageSize(),list);
 }
 public Map<String,Object> detail(Long id){
  Long actor=requireActor();IdentifyTaskDetail detail=tasks.detailMine(id);Map<String,Object> view=task(detail.task);
  view.put("file",new FileView(files.metadataMine(actor,detail.task.fileId)));
  Map<Long,Map<String,Object>> verification=new HashMap<>();
  for(Map<String,Object> v:reviews.reviewsOwned(id,actor)){Number n=(Number)v.get("resultId");if(n!=null&&!verification.containsKey(n.longValue()))verification.put(n.longValue(),v);}
  List<Map<String,Object>> results=new ArrayList<>();
  for(IdentifyResult r:detail.results){Map<String,Object> row=new LinkedHashMap<>();row.put("id",r.id);row.put("speciesId",r.speciesId);row.put("species",demo==null?null:demo.valid(r.speciesId,"ANIMAL_ID".equals(detail.task.taskType)?"ANIMAL":("PLANT_ID".equals(detail.task.taskType)?"PLANT":null)));row.put("canTransferObservation",canTransferObservation(detail.task.status,detail.task.taskType,row.get("species")!=null));row.put("canAskExpert","SUCCESS".equals(detail.task.status)&&roles.hasFunc(actor,"ASK"));row.put("source",r.resultSource);row.put("sourceLabel",StatusDict.label(StatusDict.RESULT_SOURCE,r.resultSource));row.put("score",r.score);row.put("targetCount",r.targetCount);row.put("individualCode",r.individualCode);row.put("boxesJson",r.boxesJson);row.put("description",r.description);if("INDIVIDUAL_MATCH".equals(detail.task.taskType)&&r.description!=null&&individuals!=null)try{com.fasterxml.jackson.databind.JsonNode snapshot=new com.fasterxml.jackson.databind.ObjectMapper().readTree(r.description);com.bjfu.senzhi.dto.identify.IndividualView i=individuals.getIndividual(snapshot.path("individualId").asLong());row.put("description","参考图像与待比对图像SHA-256相同，仅说明图像副本一致，生物个体身份仍待人工确认。");row.put("individual",i);if(organizations!=null&&i.getOrgId()!=null)try{row.put("orgName",organizations.detail(i.getOrgId()).getOrgName());}catch(RuntimeException unavailableName){}row.put("reference",new FileView(files.metadataMine(actor,snapshot.path("referenceFileId").asLong())));}catch(Exception inaccessible){row.put("description","当前无权核对参考档案，相关详情不再展示。");row.put("referenceUnavailable",true);}row.put("review",verification.get(r.id));results.add(row);}
  view.put("results",results);view.put("hasResults",!results.isEmpty());return view;
 }
 public static boolean canTransferObservation(String status,String type,boolean validSpecies){return "SUCCESS".equals(status)&&Arrays.asList("ANIMAL_ID","PLANT_ID").contains(type)&&validSpecies;}
 private static boolean flag(Object value){return Boolean.TRUE.equals(value)||(value instanceof Number && ((Number)value).intValue()!=0);}
 private Map<String,Object> task(IdentifyTask t){Map<String,Object> row=new LinkedHashMap<>();row.put("id",t.id);row.put("taskNo",t.taskNo);row.put("taskType",t.taskType);row.put("typeLabel",StatusDict.label(StatusDict.IDENTIFY_TYPE,t.taskType));row.put("mediaType",t.mediaType);row.put("status",t.status);row.put("statusLabel",StatusDict.label(StatusDict.IDENTIFY_TASK,t.status));row.put("callMode",t.callMode);row.put("createTime",t.createTime);row.put("finishTime",t.finishTime);row.put("errorReason",t.errorReason);
  Map<String,Object> state=reviews.deletionStateOwned(t.id,CurrentUser.id());
  row.put("protectedResult",state==null||flag(state.get("protectedResult")));
  if(state!=null && "SUCCESS".equals(t.status) && Arrays.asList("ANIMAL_ID","PLANT_ID").contains(t.taskType) && !flag(state.get("hasSpecies")))row.put("statusLabel","待鉴定");
  return row;}
}
