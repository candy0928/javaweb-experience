package com.bjfu.senzhi.identify;

import com.bjfu.senzhi.controller.identify.*;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.interceptor.LoginInterceptor;
import com.bjfu.senzhi.service.identify.LocalImageStorage;
import com.bjfu.senzhi.service.impl.identify.IdentifyFileServiceImpl;
import org.junit.*;
import org.springframework.web.context.request.*;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.beans.factory.xml.XmlBeanDefinitionReader;
import org.springframework.core.io.FileSystemResource;
import org.springframework.web.multipart.*;
import org.springframework.web.multipart.commons.CommonsMultipartResolver;
import org.springframework.web.multipart.support.DefaultMultipartHttpServletRequest;
import org.springframework.http.ResponseEntity;
import com.bjfu.senzhi.dto.Result;
import javax.servlet.*;
import javax.servlet.http.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import static org.junit.Assert.*;

/** 主干真实CommonsMultipartResolver+Controller+Service+磁盘；Mapper为内存替身，不作为MySQL联调证据。 */
public class IdentifyFileControllerTest {
    Path directory;IdentifyFileServiceTest.FakeMapper mapper;IdentifyFileController controller;
    CommonsMultipartResolver resolver;int rawStreamReads;
    @Before public void setup()throws Exception {
        IdentifyFileServiceTest.login(7L);
        Files.createDirectories(IdentifyFileServiceTest.BASE);directory=Files.createTempDirectory(IdentifyFileServiceTest.BASE,"m2-http-");
        mapper=new IdentifyFileServiceTest.FakeMapper();
        DefaultListableBeanFactory beans=new DefaultListableBeanFactory();
        new XmlBeanDefinitionReader(beans).loadBeanDefinitions("classpath:spring/spring-mvc.xml");
        resolver=beans.getBean("multipartResolver",CommonsMultipartResolver.class);
        resolver.setUploadTempDir(new FileSystemResource(directory.toFile()));
        controller=new IdentifyFileController(new IdentifyFileServiceImpl(mapper,new LocalImageStorage(directory,1024*1024)));
    }
    @After public void clean()throws Exception {
        RequestContextHolder.resetRequestAttributes();
        assertTrue(directory.toAbsolutePath().normalize().startsWith(IdentifyFileServiceTest.BASE));
        try(Stream<Path> paths=Files.walk(directory)){for(Path p:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)Files.deleteIfExists(p);}
    }
    @Test public void springResolvedMultipartUsesAuthenticatedOwnerWithoutReadingRawStreamAgain()throws Exception {
        HttpServletRequest request=request(7L,multipart("file","leaf.png","image/png",M2ImageFixtures.image("png",1)),true);
        assertEquals(0,upload(request).getCode());
        assertEquals(Long.valueOf(7),mapper.rows.get(1L).getUploaderId());assertEquals("image/png",mapper.rows.get(1L).getFileType());
    }
    @Test public void claimedImageMimeDoesNotMakeTextAnImage()throws Exception {
        reject(415,()->upload(request(7L,multipart("file","x.jpg","image/jpeg","fake".getBytes(StandardCharsets.UTF_8)),true)));
        assertEquals(0,mapper.insertCalls);
    }
    @Test public void missingSessionUserFailsBeforeService()throws Exception {
        reject(401,()->controller.upload(null,new DefaultMultipartHttpServletRequest(request(null,new byte[0],true))));assertEquals(0,mapper.insertCalls);
    }
    @Test public void wrongCsrfFailsBeforeService()throws Exception {
        reject(403,()->controller.upload(null,new DefaultMultipartHttpServletRequest(request(7L,new byte[0],false))));assertEquals(0,mapper.insertCalls);
    }
    @Test public void rejectsUnexpectedFileField()throws Exception {
        reject(422,()->upload(request(7L,multipart("avatar","x.png","image/png",M2ImageFixtures.image("png",0)),true)));
        assertEquals(0,mapper.insertCalls);
    }
    @Test public void rejectsMultipleFilesBeforePersistence()throws Exception {
        byte[] png=M2ImageFixtures.image("png",0);byte[] first=multipart("file","a.png","image/png",png);
        byte[] second=multipart("file","b.png","image/png",png);
        byte[] marker=("--"+BOUNDARY+"--\r\n").getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(first,0,first.length-marker.length);out.write(second);
        reject(422,()->upload(request(7L,out.toByteArray(),true)));assertEquals(0,mapper.insertCalls);
    }
    @Test public void multipartByteLimitIsEnforced()throws Exception {
        byte[] large=new byte[1024*1024+1];
        reject(413,()->upload(request(7L,multipart("file","x.png","image/png",large),true)));assertEquals(0,mapper.insertCalls);
    }
    @Test public void emptyMultipartImageRejected()throws Exception {
        reject(422,()->upload(request(7L,multipart("file","x.png","image/png",new byte[0]),true)));assertEquals(0,mapper.insertCalls);
    }
    @Test public void controllerListNeverAcceptsAnOwnerParameter()throws Exception {
        upload(request(7L,multipart("file","x.png","image/png",M2ImageFixtures.image("png",0)),true));
        assertEquals(0,controller.list(1,10,bind(request(8L,new byte[0],true))).getData().getTotal());
        assertEquals(1,controller.list(1,10,bind(request(7L,new byte[0],true))).getData().getTotal());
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
    @Test public void incorrectDeclaredMimeIsRejectedEvenForRealPng()throws Exception {
        reject(415,()->upload(request(7L,multipart("file","x.png","text/html",M2ImageFixtures.image("png",1)),true)));
        reject(415,()->upload(request(7L,multipart("file","x.png","image/jpeg",M2ImageFixtures.image("png",1)),true)));
        assertEquals(0,mapper.insertCalls);
    }
    @Test public void unknownTextFieldCannotInjectUploader()throws Exception {
        byte[] first=multipart("file","a.png","image/png",M2ImageFixtures.image("png",1));
        byte[] marker=("--"+BOUNDARY+"--\r\n").getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(first,0,first.length-marker.length);
        out.write(("--"+BOUNDARY+"\r\nContent-Disposition: form-data; name=\"uploaderId\"\r\n\r\n8\r\n--"+BOUNDARY+"--\r\n").getBytes(StandardCharsets.UTF_8));
        reject(422,()->upload(request(7L,out.toByteArray(),true)));assertEquals(0,mapper.insertCalls);
    }
    @Test public void moduleSizeFailureHasRealHttp413AndExactMessage() {
        ResponseEntity<?> response=(ResponseEntity<?>)controller.business(new BizException(413,LocalImageStorage.SIZE_MESSAGE),request(7L,new byte[0],true));
        assertEquals(413,response.getStatusCodeValue());
        assertEquals(LocalImageStorage.SIZE_MESSAGE,((Result<?>)response.getBody()).getMessage());
    }
    @Test public void mainResolverAcceptsExact20MiBWithMultipartEnvelope()throws Exception {
        controller=new IdentifyFileController(new IdentifyFileServiceImpl(mapper,new LocalImageStorage(directory,LocalImageStorage.MAX_IMAGE_BYTES)));
        byte[] content=Arrays.copyOf(M2ImageFixtures.image("png",1),(int)LocalImageStorage.MAX_IMAGE_BYTES);
        byte[] body=multipart("file","boundary.png","image/png",content);
        assertTrue(body.length>LocalImageStorage.MAX_IMAGE_BYTES);
        assertEquals(0,upload(request(7L,body,true)).getCode());
        assertEquals(Long.valueOf(LocalImageStorage.MAX_IMAGE_BYTES),mapper.rows.get(1L).getFileSize());
    }
    @Test public void mainGlobalOversizeApiHandlerReturnsReal413AndUnifiedJson()throws Exception {
        com.bjfu.senzhi.exception.GlobalExceptionHandler handler=new com.bjfu.senzhi.exception.GlobalExceptionHandler();
        ResponseEntity<?> response=(ResponseEntity<?>)handler.handleUploadTooLarge(new MaxUploadSizeExceededException(26214400),request(7L,new byte[0],true));
        assertEquals(413,response.getStatusCodeValue());
        assertEquals(org.springframework.http.MediaType.valueOf("application/json;charset=UTF-8"),response.getHeaders().getContentType());
        com.fasterxml.jackson.databind.JsonNode json=new com.fasterxml.jackson.databind.ObjectMapper().readTree((String)response.getBody());
        assertEquals(413,json.get("code").asInt());assertEquals(LocalImageStorage.SIZE_MESSAGE,json.get("message").asText());
    }
    @Test public void mainGlobalOversizePageReturnsErrorJspAndReal413() {
        HttpServletRequest page=new HttpServletRequestWrapper(request(7L,new byte[0],true)){
            @Override public String getRequestURI(){return "/senzhi/identify/file/list";}
        };
        org.springframework.web.servlet.ModelAndView view=(org.springframework.web.servlet.ModelAndView)new com.bjfu.senzhi.exception.GlobalExceptionHandler().handleUploadTooLarge(new MaxUploadSizeExceededException(26214400),page);
        assertEquals("error",view.getViewName());assertEquals(org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE,view.getStatus());
        assertEquals(413,view.getModel().get("code"));assertEquals(LocalImageStorage.SIZE_MESSAGE,view.getModel().get("message"));
    }
    @Test public void mainResolverRejectsRequestOver25MiB()throws Exception {
        byte[] body=multipart("file","large.png","image/png",new byte[26214401]);
        try {MultipartHttpServletRequest parsed=resolver.resolveMultipart(request(7L,body,true));resolver.cleanupMultipart(parsed);fail("Expected total request rejection");}
        catch(MaxUploadSizeExceededException expected){assertEquals(26214400,expected.getMaxUploadSize());}
        assertEquals(0,mapper.insertCalls);
    }
    @Test public void controllerRejects20MiBPlusOneBeforeOpeningMultipartFile()throws Exception {
        IdentifyFileController full=new IdentifyFileController(new IdentifyFileServiceImpl(mapper,new LocalImageStorage(directory,LocalImageStorage.MAX_IMAGE_BYTES)));
        MultipartFile tooLarge=new MultipartFile(){
            public String getName(){return "file";}public String getOriginalFilename(){return "large.png";}
            public String getContentType(){return "image/png";}public boolean isEmpty(){return false;}
            public long getSize(){return LocalImageStorage.MAX_IMAGE_BYTES+1;}
            public byte[] getBytes(){throw new AssertionError("must not read");}
            public InputStream getInputStream(){throw new AssertionError("must not open stream");}
            public void transferTo(File destination){throw new AssertionError("must not transfer");}
        };
        org.springframework.util.MultiValueMap<String,MultipartFile> parts=new org.springframework.util.LinkedMultiValueMap<>();parts.add("file",tooLarge);
        MultipartHttpServletRequest parsed=new DefaultMultipartHttpServletRequest(request(7L,new byte[0],true),parts,Collections.emptyMap(),Collections.emptyMap());
        reject(413,()->full.upload(tooLarge,parsed));assertEquals(0,mapper.insertCalls);
    }
    @Test public void mainResolverPasses20MiBPlusOneButBusinessReturnsReal413()throws Exception {
        controller=new IdentifyFileController(new IdentifyFileServiceImpl(mapper,new LocalImageStorage(directory,LocalImageStorage.MAX_IMAGE_BYTES)));
        byte[] content=Arrays.copyOf(M2ImageFixtures.image("png",1),(int)LocalImageStorage.MAX_IMAGE_BYTES+1);
        MultipartHttpServletRequest parsed=resolver.resolveMultipart(request(7L,multipart("file","large.png","image/png",content),true));
        try {
            try{controller.upload(parsed.getFile("file"),parsed);fail("Expected single-file rejection");}
            catch(BizException e){ResponseEntity<?> response=(ResponseEntity<?>)controller.business(e,parsed);assertEquals(413,response.getStatusCodeValue());assertEquals(LocalImageStorage.SIZE_MESSAGE,((Result<?>)response.getBody()).getMessage());}
        } finally {resolver.cleanupMultipart(parsed);}
        assertEquals(0,mapper.insertCalls);
    }
    Result<com.bjfu.senzhi.dto.identify.FileView> upload(HttpServletRequest raw)throws Exception {
        MultipartHttpServletRequest parsed=resolver.resolveMultipart(raw);
        int reads=rawStreamReads;
        try{return controller.upload(parsed.getFile("file"),bind(parsed));}
        finally{assertEquals("Controller must not parse raw body a second time",reads,rawStreamReads);resolver.cleanupMultipart(parsed);}
    }
    interface Call{void run()throws Exception;}
    void reject(int code,Call c)throws Exception{try{c.run();fail("Expected rejection");}catch(BizException e){assertEquals(code,e.getCode());}}
    static final String BOUNDARY="M2TestBoundary4c2f";
    static byte[] multipart(String field,String name,String mime,byte[] content)throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        out.write(("--"+BOUNDARY+"\r\nContent-Disposition: form-data; name=\""+field+"\"; filename=\""+name+"\"\r\nContent-Type: "+mime+"\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(content);out.write(("\r\n--"+BOUNDARY+"--\r\n").getBytes(StandardCharsets.UTF_8));return out.toByteArray();
    }
    static <T extends HttpServletRequest> T bind(T request) { RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));return request; }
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
                case "setAttribute":attrs.put((String)a[0],a[1]);return null;
                case "removeAttribute":attrs.remove(a[0]);return null;
                case "getAttributeNames":return Collections.enumeration(attrs.keySet());
                case "getParameterMap":return Collections.emptyMap();
                case "getParameterNames":return Collections.enumeration(Collections.<String>emptyList());
                case "getSession":return session;
                case "getMethod":return "POST";
                case "getContentType":return "multipart/form-data; boundary="+BOUNDARY;
                case "getContentLength":return body.length;
                case "getContentLengthLong":return (long)body.length;
                case "getCharacterEncoding":return "UTF-8";
                case "getContextPath":return "/senzhi";
                case "getRequestURI":return "/senzhi/api/file/upload";
                case "getHeader":return "X-CSRF-Token".equalsIgnoreCase((String)a[0])?(csrf?"unit-token":"wrong"):null;
                case "getInputStream":rawStreamReads++;return new ServletInputStream(){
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
