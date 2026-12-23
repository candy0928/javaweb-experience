package com.bjfu.senzhi.service.impl.identify;

import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.FileView;
import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.entity.identify.FileRelation;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.identify.IdentifyFileMapper;
import com.bjfu.senzhi.util.CurrentUser;
import com.bjfu.senzhi.service.identify.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import java.io.*;
import java.nio.file.Files;
import java.util.*;

@Service
public class IdentifyFileServiceImpl implements IdentifyFileService {
    private final IdentifyFileMapper mapper;
    private final LocalImageStorage storage;
    private final FileRelationTransactions relationTransactions;
    /** 兼容既有上传单元测试；关联操作必须使用注入事务执行器的构造器。 */
    public IdentifyFileServiceImpl(IdentifyFileMapper mapper, LocalImageStorage storage) { this(mapper,storage,null); }
    @Autowired public IdentifyFileServiceImpl(IdentifyFileMapper mapper,LocalImageStorage storage,FileRelationTransactions transactions) {
        this.mapper=mapper;this.storage=storage;this.relationTransactions=transactions;
    }
    private Long authenticatedActor(Long actor) {
        Long current=CurrentUser.id();
        if(current==null||current<1||actor==null||actor<1)throw new BizException(401,"请先登录");
        if(!current.equals(actor))throw new BizException(403,"不能冒用其他用户操作文件");
        return current;
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public FileView upload(Long actor, String filename, String contentType, InputStream content, long declaredSize) throws IOException {
        actor=authenticatedActor(actor);
        if(declaredSize>storage.limitFor(filename))throw new BizException(413,LocalImageStorage.sizeMessage(filename));
        final FileInfo f=storage.store(content,filename,contentType,declaredSize); f.setUploaderId(actor);
        try {
            if(TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter(){
                    @Override public void afterCompletion(int status) {
                        if(status==STATUS_ROLLED_BACK)storage.remove(f);
                        // UNKNOWN cannot safely delete: commit may have succeeded. Retain for manual reconciliation.
                    }
                });
            }
            if(mapper.insert(f)!=1 || f.getId()==null)throw new BizException(500,"文件记录保存失败");
            return new FileView(f);
        } catch(RuntimeException|Error e) { storage.remove(f);throw e; }
    }
    @Override public PageResult<FileView> pageMine(Long actor,PageQuery input) {
        actor=authenticatedActor(actor);PageQuery q=input==null?new PageQuery():new PageQuery(input.getPageNum(),input.getPageSize());
        long total=mapper.countOwned(actor);
        long last=Math.max(1,(total+q.getPageSize()-1)/q.getPageSize());
        q.setPageNum((int)Math.min(q.getPageNum(),last));
        long offset=((long)q.getPageNum()-1)*q.getPageSize();
        if(offset>Integer.MAX_VALUE)throw new BizException(422,"页码过大，请缩小查询范围");
        List<FileView> list=new ArrayList<>();
        if(total>0)for(FileInfo f:mapper.pageOwned(actor,(int)offset,q.getPageSize()))list.add(new FileView(f));
        return PageResult.of(total,q,list);
    }
    @Override public FileInfo metadataMine(Long actor,Long id) {
        actor=authenticatedActor(actor);if(id==null||id<1)throw new BizException(422,"无效的文件编号");
        // 社区等业务在写事务内确认附件后再绑定，避免与图库删除交错。
        FileInfo f=TransactionSynchronizationManager.isActualTransactionActive()
                && !TransactionSynchronizationManager.isCurrentTransactionReadOnly()
                ? mapper.lockOwnedFile(id,actor) : mapper.findOwned(id,actor);
        if(f==null)throw new BizException(404,"文件不存在或无权访问");
        return f;
    }
    @Override public InputStream openMine(Long actor,Long id)throws IOException {return Files.newInputStream(storage.ownedPath(metadataMine(actor,id)));}
    @Override public FileInfo metadataOfOwner(Long ownerId,Long id) {
        if(ownerId==null||ownerId<1||id==null||id<1)throw new BizException(422,"无效的文件编号");
        FileInfo f=mapper.findOwned(id,ownerId);
        if(f==null)throw new BizException(404,"文件不存在");
        return f;
    }
    @Override public InputStream openOfOwner(Long ownerId,Long id)throws IOException {return Files.newInputStream(storage.ownedPath(metadataOfOwner(ownerId,id)));}
    @Override public FileInfo metadataAny(Long id) {
        if(id==null||id<1)throw new BizException(422,"无效的文件编号");
        FileInfo f=mapper.findAny(id);
        if(f==null)throw new BizException(404,"文件不存在");
        return f;
    }
    @Override public InputStream openAny(Long id)throws IOException {return Files.newInputStream(storage.ownedPath(metadataAny(id)));}
    @Override public long maxImageBytes(){return storage.getMaxBytes();}
    private String businessType(String type, Long bizId) {
        if(bizId==null||bizId<1)throw new BizException(422,"业务对象编号无效");
        if(type==null||type.trim().isEmpty()||type.trim().length()>30)throw new BizException(422,"业务类型须为1至30个字符");
        return type.trim();
    }
    private FileInfo lockRelationFile(Long fileId, Long owner) {
        if(fileId==null||fileId<1)throw new BizException(422,"文件编号无效");
        relationTransactions.beforeFileLock(fileId);
        FileInfo file=mapper.lockOwnedFile(fileId,owner);
        if(file==null)throw new BizException(404,"文件不存在或无权访问");
        return file;
    }
    private FileRelationTransactions relationTransactions() {
        if(relationTransactions==null)throw new IllegalStateException("File relation transaction executor is required");
        return relationTransactions;
    }
    @Override
    public Long bind(Long fileId,String bizType,Long bizId,Long operatorId) {
        return relationTransactions().execute(()->{
            Long owner=authenticatedActor(operatorId);String type=businessType(bizType,bizId);
            lockRelationFile(fileId,owner);
            FileRelation input=new FileRelation();input.fileId=fileId;input.bizType=type;input.bizId=bizId;input.createBy=owner;
            // 影响行数允许0/1/2；不能用它区分新建、重复、恢复。当前读验证状态并取原ID。
            mapper.upsertRelation(input);
            FileRelation stored=mapper.findRelationForUpdate(fileId,type,bizId);
            if(stored==null||stored.id==null||!Integer.valueOf(0).equals(stored.deleted))
                throw new BizException(500,"文件关联保存失败");
            return stored.id;
        });
    }
    @Override
    public void unbind(Long fileId,String bizType,Long bizId,Long operatorId) {
        relationTransactions().execute(()->{
            Long owner=authenticatedActor(operatorId);String type=businessType(bizType,bizId);
            lockRelationFile(fileId,owner);
            int rows=mapper.deleteRelationLogically(fileId,type,bizId,owner);
            if(rows<0||rows>1)throw new BizException(500,"文件关联解绑异常");
            return null;
        });
    }
    @Override @Transactional(readOnly=true)
    public List<FileView> listByBiz(String bizType,Long bizId) {
        Long owner=authenticatedActor(CurrentUser.id());String type=businessType(bizType,bizId);
        List<FileView> result=new ArrayList<>();
        for(FileInfo file:mapper.listOwnedByBiz(type,bizId,owner))result.add(new FileView(file));
        return result;
    }

}
