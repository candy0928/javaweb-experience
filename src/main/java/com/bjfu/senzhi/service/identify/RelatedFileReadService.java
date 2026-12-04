package com.bjfu.senzhi.service.identify;
import com.bjfu.senzhi.dto.identify.RelatedFileContent;
import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.identify.RelatedFileReadMapper;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationAdapter;
import java.io.*;import java.nio.file.*;import java.util.*;
/** 不查业务对象表，不修改本人读取。必须由业务owner提供Spring注入的对象级授权策略。 */
@Service
public class RelatedFileReadService implements FileAccessService {
 @Autowired(required=false) private List<BizAccessPolicy> businessPolicies=Collections.emptyList();
 @Autowired private RelatedFileReadAudit audit;
 private final RelatedFileReadMapper db;private final LocalImageStorage storage;
 @Autowired(required=false) private List<RelatedFileAccessPolicy> policies=Collections.emptyList();
 @Autowired public RelatedFileReadService(RelatedFileReadMapper db,LocalImageStorage storage){this.db=db;this.storage=storage;}
 @Transactional(readOnly=true,rollbackFor=Exception.class)
 public RelatedFileContent readRelatedFile(String type,Long bizId,Long fileId)throws IOException{
  Long user=CurrentUser.id();if(user==null||user<1)throw new BizException(401,"请先登录");
  if(!Arrays.asList("QUESTION","EXPERT_PROOF","IDENTIFY_TASK","POST").contains(type)||bizId==null||bizId<1||fileId==null||fileId<1)throw new BizException(422,"附件业务参数无效");
  RelatedFileAccessPolicy selected=null;
  for(RelatedFileAccessPolicy policy:policies)if(policy.supports(type)){if(selected!=null)throw new BizException(503,"附件授权策略冲突");selected=policy;}
  if(selected==null)throw new BizException(503,"附件业务授权适配尚未就绪");
  Long expectedOwner;
  try { expectedOwner=selected.authorize(type,bizId,fileId,user); }
  catch(BizException denied) { if(denied.getCode()==403||denied.getCode()==404)throw new BizException(404,"附件不存在或不可访问");throw denied; }
  if(expectedOwner==null||expectedOwner<1)throw new BizException(404,"附件不存在或不可访问");
  FileInfo file=db.findRelated(type,bizId,fileId);
  if(file==null||!expectedOwner.equals(file.getUploaderId()))throw new BizException(404,"附件不存在或不可访问");
  return openRelated(file,user);
 }
 private RelatedFileContent openRelated(FileInfo file,Long user)throws IOException{
  if(!Arrays.asList("image/jpeg","image/png","audio/mpeg","audio/wav").contains(file.getFileType()))throw new BizException(415,"附件格式不受支持");
  final InputStream in;
  try{in=openFile(storage.ownedPath(file));}
  catch(IOException|InvalidPathException ex){throw new BizException(404,"附件暂不可读取");}
  RelatedFileContent resource=null;
  try{
   resource=new RelatedFileContent(file.getId(),file.getFileSize(),file.getMediaType(),file.getFileType(),in);
   final RelatedFileContent handle=resource;
   if(TransactionSynchronizationManager.isSynchronizationActive()){
    final String ip=CurrentUser.clientIp();
    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter(){
     @Override public void afterCommit(){recordRead(user,handle.getFileId(),ip);}
     @Override public void afterCompletion(int status){
      // Commit failure can be UNKNOWN; caller never receives the returned handle.
      if(status!=STATUS_COMMITTED)try{handle.close();}catch(IOException closeFailure){
       org.slf4j.LoggerFactory.getLogger(RelatedFileReadService.class).warn("附件流事务失败清理异常",closeFailure);
      }
     }
    });
   }
   if(!TransactionSynchronizationManager.isSynchronizationActive())recordRead(user,handle.getFileId(),CurrentUser.clientIp());
   return resource;
  }catch(RuntimeException|Error failure){
   try{if(resource!=null)resource.close();else in.close();}catch(IOException closeFailure){failure.addSuppressed(closeFailure);}
   throw failure;
  }
 }
 private void recordRead(Long actor,Long fileId,String ip){
  if(audit!=null)try{audit.record(actor,fileId,ip);}catch(RuntimeException failure){
   org.slf4j.LoggerFactory.getLogger(RelatedFileReadService.class).warn("附件读取审计失败 fileId={}",fileId,failure);
  }
 }
 @Override @Transactional(readOnly=true,rollbackFor=Exception.class)
 public com.bjfu.senzhi.dto.identify.FileContent readRelated(Long actorId,String type,Long bizId,Long fileId)throws IOException{
  authorizeRelated(actorId,type,bizId);
  if(fileId==null||fileId<1)throw new BizException(422,"附件业务参数无效");
  Long current=CurrentUser.id();
  FileInfo file=db.findRelated(type,bizId,fileId);
  if(file==null)throw new BizException(404,"附件不存在或不可访问");
  return new com.bjfu.senzhi.dto.identify.FileContent(openRelated(file,current));
 }
 @Override @Transactional(readOnly=true,rollbackFor=Exception.class)
 public java.util.List<com.bjfu.senzhi.dto.identify.RelatedFileView> listRelated(Long actorId,String type,Long bizId){
  authorizeRelated(actorId,type,bizId);
  return db.listRelated(type,bizId);
 }
 private void authorizeRelated(Long actorId,String type,Long bizId){
  Long current=CurrentUser.id();if(current==null||current<1)throw new BizException(401,"请先登录");
  if(!current.equals(actorId))throw new BizException(404,"附件不存在或不可访问");
  if(!Arrays.asList("QUESTION","EXPERT_PROOF","IDENTIFY_TASK","POST","OBSERVATION").contains(type)||bizId==null||bizId<1)
   throw new BizException(422,"附件业务参数无效");
  BizAccessPolicy selected=null;
  for(BizAccessPolicy policy:businessPolicies)if(policy.supports(type)){
   if(selected!=null)throw new BizException(503,"附件授权策略冲突");selected=policy;
  }
  if(selected==null)throw new BizException(503,"附件业务授权适配尚未就绪");
  boolean allowed;
  try{allowed=selected.canRead(current,type,bizId);}catch(BizException denied){
   if(denied.getCode()==403||denied.getCode()==404)throw new BizException(404,"附件不存在或不可访问");throw denied;
  }
  if(!allowed)throw new BizException(404,"附件不存在或不可访问");
 }
 /** 流在路径校验后打开；受保护工厂便于故障注入测试，不改变公开契约。 */
 protected InputStream openFile(Path path)throws IOException{return Files.newInputStream(path);}
}
