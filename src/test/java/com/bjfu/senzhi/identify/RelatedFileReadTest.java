package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.dto.identify.*;import com.bjfu.senzhi.entity.identify.FileInfo;import com.bjfu.senzhi.service.identify.*;import com.bjfu.senzhi.exception.BizException;
import org.junit.*;import static org.junit.Assert.*;import java.util.*;import java.nio.file.*;import java.io.*;import org.springframework.web.context.request.RequestContextHolder;
/** 真正读写临时磁盘+Mapper替身；没有MySQL关联或业务owner生产授权适配。 */
public class RelatedFileReadTest {
 interface Reader {FileInfo find(String type,Long biz,Long file);}
 static com.bjfu.senzhi.mapper.identify.RelatedFileReadMapper mapper(Reader reader){return (com.bjfu.senzhi.mapper.identify.RelatedFileReadMapper)java.lang.reflect.Proxy.newProxyInstance(RelatedFileReadTest.class.getClassLoader(),new Class[]{com.bjfu.senzhi.mapper.identify.RelatedFileReadMapper.class},(o,m,a)->{if(m.getName().equals("findRelated"))return reader.find((String)a[0],(Long)a[1],(Long)a[2]);throw new UnsupportedOperationException(m.getName());});}
 IdentifyFileServiceTest f;RelatedFileReadService service;FileInfo file;boolean relation=true,allowed=true;Long owner=7L;
 @Before public void setup()throws Exception{f=new IdentifyFileServiceTest();f.setup();Long id=f.upload(7L,"test.png",M2ImageFixtures.image("png",0)).getFileId();file=f.mapper.rows.get(id);service=new RelatedFileReadService(mapper((t,b,i)->relation&&file.getDeleted()==0?file:null),f.storage);
  ObservationIndividualCreationTest.set(service,"policies",Arrays.asList(new RelatedFileAccessPolicy(){public boolean supports(String type){return true;}public Long authorize(String t,Long b,Long id,Long actor){if(!allowed)throw new BizException(403,"unauthorized object");return owner;}}));IdentifyFileServiceTest.login(8L);
 }
 @After public void cleanup()throws Exception{f.clean();}
 void reject(int code,String type)throws Exception{try(RelatedFileContent c=service.readRelatedFile(type,1L,file.getId())){fail();}catch(BizException e){assertEquals(code,e.getCode());}}
 @Test public void fourTypesAllowAuthorizedCrossUserReading()throws Exception{for(String t:Arrays.asList("QUESTION","EXPERT_PROOF","IDENTIFY_TASK","POST"))try(RelatedFileContent c=service.readRelatedFile(t,1L,file.getId())){assertTrue(c.getStream().read()>=0);assertEquals(file.getId(),c.getFileId());}}
 @Test public void whitelistRequired()throws Exception{reject(422,"FAKE");}
 @Test public void relationRequired()throws Exception{relation=false;reject(404,"QUESTION");}
 @Test public void unboundRelationRejected()throws Exception{relation=false;reject(404,"EXPERT_PROOF");}
 @Test public void deletedFileRejected()throws Exception{file.setDeleted(1);reject(404,"QUESTION");}
 @Test public void missingDiskFileRejected()throws Exception{Files.delete(f.storage.ownedPath(file));reject(404,"QUESTION");}
 @Test public void unauthorizedBusinessRejected()throws Exception{allowed=false;reject(404,"QUESTION");}
 @Test public void contextOwnerMustMatchActualFileOwner()throws Exception{owner=99L;reject(404,"QUESTION");}
 @Test public void pathTraversalRejectedWithoutDisclosure()throws Exception{file.setServerPath("../secret");try{reject(404,"QUESTION");}finally{file.setServerPath("missing");}}
 @Test public void missingPolicyFailsClosed()throws Exception{ObservationIndividualCreationTest.set(service,"policies",Collections.emptyList());reject(503,"QUESTION");}
 @Test public void loginRequired()throws Exception{RequestContextHolder.resetRequestAttributes();reject(401,"QUESTION");}
 @Test public void responseContainsNoPathOrFileInfo(){for(java.lang.reflect.Method m:RelatedFileContent.class.getMethods())assertFalse(m.getName().toLowerCase().contains("path"));}
}
