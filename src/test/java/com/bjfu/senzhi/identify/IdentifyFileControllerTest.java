package com.bjfu.senzhi.identify;

import com.bjfu.senzhi.controller.identify.*;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.interceptor.LoginInterceptor;
import com.bjfu.senzhi.service.identify.LocalImageStorage;
import com.bjfu.senzhi.service.impl.identify.IdentifyFileServiceImpl;
import org.junit.*;
import javax.servlet.*;
import javax.servlet.http.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import static org.junit.Assert.*;

/** 真实multipart解析+Controller+Service+磁盘；Mapper为内存替身，不作为MySQL联调证据。 */
public class IdentifyFileControllerTest {
    Path directory;IdentifyFileServiceTest.FakeMapper mapper;IdentifyFileController controller;
    @Before public void setup()throws Exception {
        Files.createDirectories(IdentifyFileServiceTest.BASE);directory=Files.createTempDirectory(IdentifyFileServiceTest.BASE,"m2-http-");
        mapper=new IdentifyFileServiceTest.FakeMapper();
        controller=new IdentifyFileController(new IdentifyFileServiceImpl(mapper,new LocalImageStorage(directory,1024*1024)));
    }
    @After public void clean()throws Exception {
        assertTrue(directory.toAbsolutePath().normalize().startsWith(IdentifyFileServiceTest.BASE));
        try(Stream<Path> paths=Files.walk(directory)){for(Path p:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)Files.deleteIfExists(p);}
    }
    @Test public void realMultipartIgnoresClaimedMimeAndUsesAuthenticatedOwner()throws Exception {
        HttpServletRequest request=request(7L,multipart("file","leaf.png","text/html",M2ImageFixtures.image("png",1)),true);
        assertEquals(0,controller.upload(request).getCode());
        assertEquals(Long.valueOf(7),mapper.rows.get(1L).getUploaderId());assertEquals("image/png",mapper.rows.get(1L).getFileType());
    }
    @Test public void claimedImageMimeDoesNotMakeTextAnImage()throws Exception {
        reject(415,()->controller.upload(request(7L,multipart("file","x.jpg","image/jpeg","fake".getBytes(StandardCharsets.UTF_8)),true)));
        assertEquals(0,mapper.insertCalls);
    }
    @Test public void missingSessionUserFailsBeforeParsing()throws Exception {
        reject(401,()->controller.upload(request(null,new byte[0],true)));assertEquals(0,mapper.insertCalls);
    }
    @Test public void wrongCsrfFailsBeforeParsing()throws Exception {
        reject(403,()->controller.upload(request(7L,new byte[0],false)));assertEquals(0,mapper.insertCalls);
    }
    @Test public void rejectsUnexpectedFileField()throws Exception {
        reject(422,()->controller.upload(request(7L,multipart("avatar","x.png","image/png",M2ImageFixtures.image("png",0)),true)));
        assertEquals(0,mapper.insertCalls);
    }
    @Test public void rejectsMultipleFilesBeforePersistence()throws Exception {
        byte[] png=M2ImageFixtures.image("png",0);byte[] first=multipart("file","a.png","image/png",png);
        byte[] second=multipart("file","b.png","image/png",png);
        byte[] marker=("--"+BOUNDARY+"--\r\n").getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(first,0,first.length-marker.length);out.write(second);
        reject(422,()->controller.upload(request(7L,out.toByteArray(),true)));assertEquals(0,mapper.insertCalls);
    }
    @Test public void multipartByteLimitIsEnforced()throws Exception {
        byte[] large=new byte[1024*1024+1];
        reject(413,()->controller.upload(request(7L,multipart("file","x.png","image/png",large),true)));assertEquals(0,mapper.insertCalls);
    }
    @Test public void emptyMultipartImageRejected()throws Exception {
        reject(422,()->controller.upload(request(7L,multipart("file","x.png","image/png",new byte[0]),true)));assertEquals(0,mapper.insertCalls);
    }
    @Test public void controllerListNeverAcceptsAnOwnerParameter()throws Exception {
        controller.upload(request(7L,multipart("file","x.png","image/png",M2ImageFixtures.image("png",0)),true));
        assertEquals(0,controller.list(1,10,request(8L,new byte[0],true)).getData().getTotal());
        assertEquals(1,controller.list(1,10,request(7L,new byte[0],true)).getData().getTotal());
    }
    @Test public void actualLoginInterceptorRejectsAnonymousApiRequest()throws Exception {
        final int[] status={0};StringWriter body=new StringWriter();
        HttpServletResponse response=(HttpServletResponse)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{HttpServletResponse.class},(o,m,a)->{
            if(m.getName().equals("setStatus")){status[0]=(Integer)a[0];return null;}
            if(m.getName().equals("getWriter"))return new PrintWriter(body);
            return defaultValue(m.getReturnType());
        });
        assertFalse(new LoginInterceptor().preHandle(request(null,new byte[0],false),response,new Object()));
        assertEquals(401,status[0]);assertTrue(body.toString().contains("A0201"));
    }
    interface Call{void run()throws Exception;}
    void reject(int code,Call c)throws Exception{try{c.run();fail("Expected rejection");}catch(BizException e){assertEquals(code,e.getCode());}}
    static final String BOUNDARY="M2TestBoundary4c2f";
    static byte[] multipart(String field,String name,String mime,byte[] content)throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        out.write(("--"+BOUNDARY+"\r\nContent-Disposition: form-data; name=\""+field+"\"; filename=\""+name+"\"\r\nContent-Type: "+mime+"\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(content);out.write(("\r\n--"+BOUNDARY+"--\r\n").getBytes(StandardCharsets.UTF_8));return out.toByteArray();
    }
    HttpServletRequest request(Long user,byte[] body,boolean csrf) {
        Map<String,Object> attrs=new HashMap<>(),sessionAttrs=new HashMap<>();sessionAttrs.put(IdentifyFileController.SESSION_CSRF,"unit-token");
        if(user!=null){SysUser actor=new SysUser();actor.setId(user);attrs.put(LoginInterceptor.SESSION_USER,actor);}
        HttpSession session=(HttpSession)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{HttpSession.class},(o,m,a)->{
            if(m.getName().equals("getAttribute"))return sessionAttrs.get(a[0]);
            if(m.getName().equals("setAttribute")){sessionAttrs.put((String)a[0],a[1]);return null;}
            return defaultValue(m.getReturnType());
        });
        return (HttpServletRequest)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{HttpServletRequest.class},(o,m,a)->{
            switch(m.getName()){
                case "getAttribute":return attrs.get(a[0]);
                case "getSession":return session;
                case "getMethod":return "POST";
                case "getContentType":return "multipart/form-data; boundary="+BOUNDARY;
                case "getContentLength":return body.length;
                case "getContentLengthLong":return (long)body.length;
                case "getCharacterEncoding":return "UTF-8";
                case "getContextPath":return "/senzhi";
                case "getRequestURI":return "/senzhi/api/file/upload";
                case "getHeader":return "X-CSRF-Token".equalsIgnoreCase((String)a[0])?(csrf?"unit-token":"wrong"):null;
                case "getInputStream":return new ServletInputStream(){
                    final ByteArrayInputStream in=new ByteArrayInputStream(body);
                    public int read(){return in.read();}
                    public boolean isFinished(){return in.available()==0;}
                    public boolean isReady(){return true;}
                    public void setReadListener(ReadListener listener){}
                };
                default:return defaultValue(m.getReturnType());
            }
        });
    }
    static Object defaultValue(Class<?> type){if(type==boolean.class)return false;if(type==int.class)return 0;if(type==long.class)return 0L;return null;}
}
