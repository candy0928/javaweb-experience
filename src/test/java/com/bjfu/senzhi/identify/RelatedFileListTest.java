package com.bjfu.senzhi.identify;
import org.junit.*;import static org.junit.Assert.*;import java.util.*;import com.bjfu.senzhi.service.identify.*;import com.bjfu.senzhi.dto.identify.*;import com.bjfu.senzhi.entity.identify.FileInfo;import com.bjfu.senzhi.mapper.identify.RelatedFileReadMapper;import com.bjfu.senzhi.exception.BizException;import org.apache.ibatis.session.Configuration;import org.apache.ibatis.builder.xml.XMLMapperBuilder;import java.io.InputStream;
/** Mapper/授权替身与真实MyBatis解析，不代表真实MySQL或成员5业务联调。 */
public class RelatedFileListTest {
 RelatedFileReadTest f;RelatedFileReadService service;boolean allowed=true,bound=true;int queries,reads;
 @Before public void setup()throws Exception{f=new RelatedFileReadTest();f.setup();service=new RelatedFileReadService(new RelatedFileReadMapper(){public FileInfo findRelated(String t,Long b,Long id){reads++;return bound&&f.file.getDeleted()==0?f.file:null;}public List<RelatedFileView> listRelated(String t,Long b){queries++;if(!bound||f.file.getDeleted()!=0)return Collections.emptyList();RelatedFileView v=new RelatedFileView();v.setFileId(f.file.getId());v.setMediaType("IMAGE");return Arrays.asList(v);}},f.f.storage);ObservationIndividualCreationTest.set(service,"businessPolicies",Arrays.asList(new BizAccessPolicy(){public boolean supports(String t){return true;}public boolean canRead(Long a,String t,Long b){return allowed;}}));}
 @After public void clean()throws Exception{f.cleanup();}
 void reject(int expected,Long actor){try{service.listRelated(actor,"QUESTION",1L);fail();}catch(BizException e){assertEquals(expected,e.getCode());}}
 @Test public void authorizedCrossOwnerSucceeds(){assertEquals(Long.valueOf(7),f.file.getUploaderId());assertEquals(1,service.listRelated(8L,"QUESTION",1L).size());}
 @Test public void unauthorized404(){allowed=false;reject(404,8L);assertEquals(0,queries);}
 @Test public void missingPolicyFailsClosed()throws Exception{ObservationIndividualCreationTest.set(service,"businessPolicies",Collections.emptyList());reject(503,8L);}
 @Test public void forgedActor404(){reject(404,7L);assertEquals(0,queries);}
 @Test public void noAttachmentsEmpty(){bound=false;assertTrue(service.listRelated(8L,"QUESTION",1L).isEmpty());}
 @Test public void unboundExcluded(){bound=false;assertTrue(service.listRelated(8L,"EXPERT_PROOF",1L).isEmpty());}
 @Test public void rebindVisible(){bound=false;assertTrue(service.listRelated(8L,"QUESTION",1L).isEmpty());bound=true;assertEquals(1,service.listRelated(8L,"QUESTION",1L).size());}
 @Test public void deletedFileExcluded(){f.file.setDeleted(1);assertTrue(service.listRelated(8L,"QUESTION",1L).isEmpty());}
 @Test public void onlyTwoSafeFields()throws Exception{com.fasterxml.jackson.databind.JsonNode json=new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(service.listRelated(8L,"QUESTION",1L).get(0));assertEquals(2,json.size());assertTrue(json.has("fileId"));assertTrue(json.has("mediaType"));}
 @Test public void listDoesNotGrantContentAccess()throws Exception{service.listRelated(8L,"QUESTION",1L);allowed=false;try(FileContent c=service.readRelated(8L,"QUESTION",1L,f.file.getId())){fail();}catch(BizException e){assertEquals(404,e.getCode());}assertEquals(0,reads);}
 @Test public void oneQueryNoContentOrOwnerLookup(){service.listRelated(8L,"QUESTION",1L);assertEquals(1,queries);assertEquals(0,reads);}
 @Test public void ownerListByBizStillIsolated(){FileRelationServiceTest other=new FileRelationServiceTest();other.setup();try{other.sharedBusinessStillReturnsOnlyOwnFiles();}finally{other.cleanup();}}
 @Test public void mapperProjectionAndBoundParameters()throws Exception{Configuration c=new Configuration();String p="mybatis/mapper/RelatedFileReadMapper.xml";try(InputStream in=getClass().getClassLoader().getResourceAsStream(p)){new XMLMapperBuilder(in,c,p,c.getSqlFragments()).parse();}Map<String,Object> args=new HashMap<>();args.put("type","QUESTION");args.put("biz",1L);org.apache.ibatis.mapping.BoundSql b=c.getMappedStatement("com.bjfu.senzhi.mapper.identify.RelatedFileReadMapper.listRelated").getBoundSql(args);String s=b.getSql().toLowerCase();assertTrue(s.contains("r.deleted=0"));assertTrue(s.contains("f.deleted=0"));assertFalse(s.contains("server_path"));assertFalse(s.contains("uploader_id"));assertFalse(s.contains("f.*"));assertEquals(2,b.getParameterMappings().size());}
}
