package com.bjfu.senzhi.controller.identify;

import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.FileView;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.interceptor.LoginInterceptor;
import com.bjfu.senzhi.service.identify.IdentifyFileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import javax.servlet.http.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.slf4j.*;

@Controller
public class IdentifyFileController {
    public static final String SESSION_CSRF="m2FileUploadCsrf";
    private static final Logger log=LoggerFactory.getLogger(IdentifyFileController.class);
    @Autowired private com.bjfu.senzhi.service.RoleService roles;
    @Autowired private com.bjfu.senzhi.service.identify.IdentifySearchService search;
    @Autowired private com.bjfu.senzhi.service.identify.GalleryService gallery;
    private final IdentifyFileService files;
    @Autowired private com.bjfu.senzhi.service.identify.FileAccessService access;
    @Autowired public IdentifyFileController(IdentifyFileService files){this.files=files;}
    private Long actor(HttpServletRequest r){
        Object value=r.getAttribute(LoginInterceptor.SESSION_USER);
        Long id=value instanceof SysUser?((SysUser)value).getId():null;
        if(id==null||id<1)throw new BizException(401,"请先登录");return id;
    }
    private String csrf(HttpServletRequest r){
        HttpSession s=r.getSession();synchronized(s){Object token=s.getAttribute(SESSION_CSRF);
            if(token==null){token=UUID.randomUUID().toString();s.setAttribute(SESSION_CSRF,token);}return token.toString();}
    }
    private void verifyCsrf(HttpServletRequest r){
        HttpSession s=r.getSession(false);Object expected=s==null?null:s.getAttribute(SESSION_CSRF);
        String supplied=r.getHeader("X-CSRF-Token");
        if(expected==null||supplied==null||!MessageDigest.isEqual(expected.toString().getBytes(StandardCharsets.UTF_8),supplied.getBytes(StandardCharsets.UTF_8)))
            throw new BizException(403,"页面已过期，请刷新后重试");
    }
    private void model(Model model,HttpServletRequest r){
        java.util.Map<String,Boolean> permissions=new java.util.LinkedHashMap<>();
        Object existing=model.asMap().get("workbenchPermissions");
        if(existing instanceof java.util.Map)permissions.putAll((java.util.Map<String,Boolean>)existing);
        permissions.put("IDENTIFY",roles!=null&&roles.hasFunc(actor(r),"IDENTIFY"));
        model.addAttribute("workbenchPermissions",permissions);
        model.addAttribute("uploadCsrf",csrf(r));model.addAttribute("maxImageBytes",files.maxImageBytes());
        model.addAttribute("pageSizes",Arrays.asList(10,20,50,100));
    }
    @GetMapping("/identify/file/list")
    public String page(@RequestParam(value="pageNum",defaultValue="1")int pageNum,
                       @RequestParam(value="pageSize",defaultValue="10")int pageSize,
                       @RequestParam(value="keyword",required=false)String keyword,
                       @RequestParam(value="mediaType",required=false)String mediaType,
                       @RequestParam(value="fileType",required=false)String fileType,
                       HttpServletRequest r,Model model){
        Long uid = actor(r);model(model,r);
        boolean galleryAdmin = roles != null && roles.hasFunc(uid, "USER_ADMIN");
        boolean galleryAll = galleryAdmin && "all".equals(r.getParameter("scope"))
                && !"audio".equals(r.getParameter("module"));
        // 类型与格式筛选：只接受白名单，避免把任意值拼进 SQL
        // 知音入口固定查询音频，防止重置、翻页或改参数后混入图片；计数和分页使用同一条件。
        boolean workbench = "workbench".equals(r.getParameter("shell"));
          String media = "audio".equals(r.getParameter("module")) ? "AUDIO" : (workbench ? null : "IMAGE");
          if (galleryAll) media = "IMAGE";
        String format = formatFilter(fileType);
        // 类型与格式冲突时以类型为准（选"图片"却选 MP3 时忽略格式，避免空列表）
        if (media != null && format != null
                && !("IMAGE".equals(media) ? format.startsWith("image/") : format.startsWith("audio/"))) {
            format = null;
        }
        java.util.Map<String,String> filters=new java.util.LinkedHashMap<String,String>();
        filters.put("keyword",keyword==null?"":keyword);
        filters.put("mediaType",media==null?"":media);
        filters.put("fileType",format==null?"":format);
        model.addAttribute("listFilters",filters);
        model.addAttribute("mediaType",filters.get("mediaType"));
        model.addAttribute("fileType",filters.get("fileType"));
        if (workbench) filters.put("shell","workbench");
        if ("audio".equals(r.getParameter("module"))) filters.put("module","audio");
        String sort = r.getParameter("sort");
        if (!Arrays.asList("name","size","oldest").contains(sort)) sort = "newest";
        filters.put("sort",sort);
        if (galleryAll) filters.put("scope","all");
        PageResult<FileView> page = galleryAll
                ? search.filesAll(new PageQuery(pageNum,pageSize),keyword,media,format,sort)
                : search.files(new PageQuery(pageNum,pageSize),keyword,media,format,sort);
        model.addAttribute("page",page);
        java.util.List<Long> ids = new java.util.ArrayList<>();
        for (FileView item : page.getList()) if ("IMAGE".equals(item.getMediaType())) ids.add(item.getFileId());
        model.addAttribute("usedImages", gallery.used(ids));
        model.addAttribute("galleryAdmin", galleryAdmin);
        model.addAttribute("galleryScope", galleryAll ? "all" : "mine");
        return "identify/file_list";
    }

    /** 介质白名单：IMAGE / AUDIO */
    private static String mediaFilter(String value){
        return Arrays.asList("IMAGE","AUDIO").contains(value)?value:null;
    }

    /** 格式白名单：图片与音频各两种 */
    private static String formatFilter(String value){
        return Arrays.asList("image/jpeg","image/png","audio/mpeg","audio/wav").contains(value)?value:null;
    }
    @GetMapping("/api/file/list") @ResponseBody
    public Result<PageResult<FileView>> list(@RequestParam(value="pageNum",defaultValue="1")int pageNum,
             @RequestParam(value="pageSize",defaultValue="10")int pageSize,HttpServletRequest r){
        return Result.ok(files.pageMine(actor(r),new PageQuery(pageNum,pageSize)));
    }
    @PostMapping("/api/file/upload") @ResponseBody
    public Result<FileView> upload(@RequestParam(value="file",required=false) MultipartFile file,HttpServletRequest r)throws IOException {
        Long actor=actor(r);verifyCsrf(r);
        if(!(r instanceof MultipartHttpServletRequest))throw new BizException(415,"请使用multipart上传图片");
        MultipartImageReader.validateResolved((MultipartHttpServletRequest)r,file,files.maxImageBytes());
        try(InputStream in=file.getInputStream()) {
            return Result.ok(files.upload(actor,file.getOriginalFilename(),file.getContentType(),in,file.getSize()));
        }
    }
    @PostMapping("/api/file/{id}/rename") @ResponseBody
    public Result<Void> rename(@PathVariable("id") Long id, @RequestParam("base") String base, HttpServletRequest request) {
        Long user = actor(request);
        verifyCsrf(request);
        gallery.rename(user, id, base);
        return Result.ok();
    }

    @PostMapping("/api/file/batchDelete") @ResponseBody
    public Result<Integer> remove(@RequestParam("ids") java.util.List<Long> ids, HttpServletRequest request) {
        Long user = actor(request);
        verifyCsrf(request);
        return Result.ok(gallery.remove(user, ids));
    }

    @GetMapping("/api/file/{id}/thumbnail")
    public void thumbnail(@PathVariable("id") Long id, HttpServletRequest request, HttpServletResponse response) throws IOException {
        Long user = actor(request);
        boolean adminView = roles != null && roles.hasFunc(user, "USER_ADMIN");
        FileInfo meta = adminView ? files.metadataAny(id) : files.metadataMine(user,id);
        if (!"IMAGE".equals(meta.getMediaType())) throw new BizException(415,"只支持图片");
        try (InputStream in = adminView ? files.openAny(id) : files.openMine(user,id);
             javax.imageio.stream.ImageInputStream stream = new javax.imageio.stream.MemoryCacheImageInputStream(in)) {
            java.util.Iterator<javax.imageio.ImageReader> readers = javax.imageio.ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new BizException(415,"无法生成缩略图");
            javax.imageio.ImageReader reader = readers.next();
            try {
                reader.setInput(stream,true,true);
                int step = Math.max(1, (Math.max(reader.getWidth(0),reader.getHeight(0))+479)/480);
                javax.imageio.ImageReadParam options = reader.getDefaultReadParam();
                options.setSourceSubsampling(step,step,0,0);
                java.awt.image.BufferedImage image = reader.read(0,options);
                response.setHeader("Cache-Control","private, no-store");
                response.setHeader("X-Content-Type-Options","nosniff");
                response.setContentType("image/png");
                javax.imageio.ImageIO.write(image,"png",response.getOutputStream());
            } finally {
                reader.dispose();
            }
        }
    }

    @GetMapping("/api/file/{id}/content")
    public void content(@PathVariable("id")Long id,HttpServletRequest r,HttpServletResponse response)throws IOException {
        Long actor=actor(r);boolean adminView=roles!=null&&roles.hasFunc(actor,"USER_ADMIN");
        FileInfo f=adminView?files.metadataAny(id):files.metadataMine(actor,id);
        if(!Arrays.asList("image/png","image/jpeg","audio/mpeg","audio/wav").contains(f.getFileType()))throw new BizException(415,"文件格式不受支持");
        try(InputStream in=adminView?files.openAny(id):files.openMine(actor,id)){
            String type=f.getFileType();
            response.setContentType(type);response.setContentLengthLong(f.getFileSize());
            response.setHeader("X-Content-Type-Options","nosniff");response.setHeader("Cache-Control","private, no-store");
            response.setHeader("Content-Disposition","inline");
            byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)response.getOutputStream().write(b,0,n);
        }
    }
    @GetMapping("/api/file/biz/{bizType}/{bizId}/content")
    public void relatedContent(@PathVariable("bizType")String type,@PathVariable("bizId")Long bizId,
            @RequestParam("fileId")Long fileId,HttpServletRequest request,HttpServletResponse response)throws IOException{
        HttpSession session=request.getSession(false);
        Object value=session==null?null:session.getAttribute(LoginInterceptor.SESSION_USER);
        Long id=value instanceof SysUser?((SysUser)value).getId():null;
        if(id==null)throw new BizException(401,"请先登录");
        try(com.bjfu.senzhi.dto.identify.FileContent content=access.readRelated(id,type,bizId,fileId)){
            FileInfo metadata=content.getMetadata();
            response.setContentType(metadata.getFileType());response.setContentLengthLong(metadata.getFileSize());
            response.setHeader("X-Content-Type-Options","nosniff");response.setHeader("Cache-Control","private, no-store");
            response.setHeader("Content-Disposition","inline");
            byte[] buffer=new byte[8192];int n;
            while((n=content.getContent().read(buffer))!=-1)response.getOutputStream().write(buffer,0,n);
        }
    }
    @ExceptionHandler(BizException.class)
    public Object business(BizException e,HttpServletRequest r){return error(e.getCode(),e.getMessage(),r);}
    @ExceptionHandler({org.springframework.beans.TypeMismatchException.class,
            org.springframework.web.bind.MissingServletRequestParameterException.class,
            org.springframework.http.converter.HttpMessageNotReadableException.class})
    public Object badRequest(Exception e,HttpServletRequest r){
        return error(400,"请求参数格式不正确，请检查输入",r);
    }
    @ExceptionHandler(Exception.class)
    public Object failure(Exception e,HttpServletRequest r){
        log.error("成员2文件请求失败",e);return error(500,"文件服务暂不可用，请稍后重试",r);
    }
    private Object error(int code,String message,HttpServletRequest r){
        if(r.getRequestURI().startsWith(r.getContextPath()+"/api/file/"))return ResponseEntity.status(code).body(Result.fail(code,message));
        ModelAndView view=new ModelAndView("identify/file_list");view.setStatus(org.springframework.http.HttpStatus.valueOf(code));
        view.addObject("error",message);view.addObject("maxImageBytes",files.maxImageBytes());view.addObject("uploadCsrf",csrf(r));
        return view;
    }
}
