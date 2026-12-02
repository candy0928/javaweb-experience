package com.bjfu.senzhi.service.impl.identify;

import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.FileView;
import com.bjfu.senzhi.entity.identify.FileInfo;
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
    @Autowired public IdentifyFileServiceImpl(IdentifyFileMapper mapper, LocalImageStorage storage) { this.mapper=mapper;this.storage=storage; }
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
        FileInfo f=mapper.findOwned(id,actor);
        if(f==null)throw new BizException(404,"文件不存在或无权访问");
        return f;
    }
    @Override public InputStream openMine(Long actor,Long id)throws IOException {return Files.newInputStream(storage.ownedPath(metadataMine(actor,id)));}
    @Override public long maxImageBytes(){return storage.getMaxBytes();}
}
