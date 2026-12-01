package com.bjfu.senzhi.controller.identify;

import com.bjfu.senzhi.exception.BizException;
import org.apache.commons.fileupload.*;
import org.apache.commons.fileupload.servlet.ServletFileUpload;
import javax.servlet.http.HttpServletRequest;
import java.io.*;

/** 只使用已有Commons FileUpload流式解析，不注册公共multipartResolver，不信任part MIME。 */
public final class MultipartImageReader {
    private MultipartImageReader() { }
    public static ImagePart read(HttpServletRequest request,long maxBytes)throws IOException {
        if(!ServletFileUpload.isMultipartContent(request))throw new BizException(415,"请使用multipart上传图片");
        ServletFileUpload parser=new ServletFileUpload();parser.setHeaderEncoding("UTF-8");
        parser.setSizeMax(maxBytes+65536);parser.setFileSizeMax(maxBytes);
        ImagePart result=null;int parts=0;
        try {
            FileItemIterator items=parser.getItemIterator(request);
            while(items.hasNext()) {
                FileItemStream item=items.next();
                if(++parts>4)throw new BizException(422,"上传字段过多");
                try(InputStream in=item.openStream()) {
                    if(item.isFormField()) {
                        // Old upload contract may supply bizType; it is a hint, never a trusted business association.
                        if(!"bizType".equals(item.getFieldName()))throw new BizException(422,"不支持的上传字段");
                        int length=0;while(in.read()!=-1)if(++length>64)throw new BizException(422,"业务类型过长");
                        continue;
                    }
                    if(!"file".equals(item.getFieldName())||result!=null)throw new BizException(422,"每次只能上传一张图片，字段名为file");
                    String name=item.getName();ByteArrayOutputStream out=new ByteArrayOutputStream();
                    byte[] buffer=new byte[8192];long size=0;int n;
                    while((n=in.read(buffer))!=-1) {size+=n;if(size>maxBytes)throw new BizException(413,"图片超过当前上传大小限制");out.write(buffer,0,n);}
                    result=new ImagePart(name,out.toByteArray());
                }
            }
        } catch(FileUploadException e) {
            if(e instanceof FileUploadBase.SizeLimitExceededException || e instanceof FileUploadBase.FileSizeLimitExceededException)
                throw new BizException(413,"图片超过当前上传大小限制");
            throw new BizException(422,"上传请求格式不正确");
        } catch(IOException e) {
            Throwable cause=e.getCause();
            if(cause instanceof FileUploadBase.SizeLimitExceededException || cause instanceof FileUploadBase.FileSizeLimitExceededException)
                throw new BizException(413,"图片超过当前上传大小限制");
            throw e;
        } catch(InvalidFileNameException e) {throw new BizException(422,"文件名不合法");}
        if(result==null)throw new BizException(422,"请选择图片");
        return result;
    }
    public static final class ImagePart {
        public final String filename;public final byte[] bytes;
        ImagePart(String name,byte[] bytes){this.filename=name;this.bytes=bytes;}
    }
}
