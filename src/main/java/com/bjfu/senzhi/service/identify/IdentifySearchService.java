package com.bjfu.senzhi.service.identify;
import com.bjfu.senzhi.dto.*;import com.bjfu.senzhi.dto.identify.*;import com.bjfu.senzhi.entity.identify.*;import com.bjfu.senzhi.mapper.identify.IdentifySearchMapper;import com.bjfu.senzhi.util.CurrentUser;import com.bjfu.senzhi.exception.BizException;import org.springframework.stereotype.Service;import org.springframework.beans.factory.annotation.Autowired;import java.util.*;
@Service public class IdentifySearchService {
 @Autowired private IdentifySearchMapper db;
 @Autowired private com.bjfu.senzhi.service.RoleService roles;
 private Long actor(){Long id=CurrentUser.id();if(id==null)throw new BizException(401,"请先登录");return id;}
 private String key(String v){String s=v==null?"":v.trim();if(s.length()>80)throw new BizException(422,"关键词不能超过80字");return s;}
 private PageQuery query(PageQuery input,long total){PageQuery q=new PageQuery(input.getPageNum(),input.getPageSize());q.setPageNum((int)Math.min(q.getPageNum(),Math.max(1,(total+q.getPageSize()-1)/q.getPageSize())));if((long)(q.getPageNum()-1)*q.getPageSize()>Integer.MAX_VALUE)throw new BizException(422,"页码过大");return q;}
 public PageResult<IdentifyTask> tasks(PageQuery input,String word){return tasks(input,word,null);}
 public PageResult<IdentifyTask> tasks(PageQuery input,String word,String mediaType){Long user=actor();if(!roles.hasFunc(user,"IDENTIFY"))throw new BizException(403,"无识别权限");String k=key(word);long total=db.tasks(user,k,mediaType);PageQuery q=query(input,total);return PageResult.of(total,q,db.taskPage(user,k,mediaType,q.getOffset(),q.getPageSize()));}
 public PageResult<FileView> files(PageQuery input,String word){return files(input,word,null,null);}
    public PageResult<FileView> files(PageQuery input,String word,String mediaType,String fileType){
        return files(input,word,mediaType,fileType,"newest");
    }
    public PageResult<FileView> files(PageQuery input,String word,String mediaType,String fileType,String sort){
        return files(input,word,mediaType,fileType,sort,false);
    }
    /** 管理员图库：不限上传者（仅图片），其余条件与 files 相同。 */
    public PageResult<FileView> filesAll(PageQuery input,String word,String mediaType,String fileType,String sort){
        return files(input,word,mediaType,fileType,sort,true);
    }
    private PageResult<FileView> files(PageQuery input,String word,String mediaType,String fileType,String sort,boolean allOwners){
        Long user=actor();String k=key(word);
        long total=db.files(user,k,mediaType,fileType,allOwners);PageQuery q=query(input,total);
        List<FileView> views=new ArrayList<>();
        for(FileInfo f:db.filePage(user,k,mediaType,fileType,allOwners,sort,q.getOffset(),q.getPageSize()))views.add(new FileView(f));
        return PageResult.of(total,q,views);
    }
}