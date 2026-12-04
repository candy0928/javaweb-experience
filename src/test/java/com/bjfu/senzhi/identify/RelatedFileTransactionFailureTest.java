package com.bjfu.senzhi.identify;
import org.junit.*;import static org.junit.Assert.*;import java.io.*;import java.nio.file.Path;import java.util.*;
import com.bjfu.senzhi.service.identify.*;import com.bjfu.senzhi.dto.identify.RelatedFileContent;
import org.springframework.aop.framework.ProxyFactory;import org.springframework.transaction.*;import org.springframework.transaction.support.*;import org.springframework.transaction.interceptor.TransactionInterceptor;import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
public class RelatedFileTransactionFailureTest {
 RelatedFileReadTest f; Tracking stream;RelatedFileReadService target;boolean commitFails;
 static class Tracking extends ByteArrayInputStream {int closes;Tracking(){super(new byte[]{1,2,3});}public void close()throws IOException{closes++;super.close();}}
 @Before public void setup()throws Exception{f=new RelatedFileReadTest();f.setup();stream=new Tracking();
  target=new RelatedFileReadService(RelatedFileReadTest.mapper((t,b,id)->f.file),f.f.storage){@Override protected InputStream openFile(Path path){return stream;}};
  java.lang.reflect.Field field=RelatedFileReadService.class.getDeclaredField("policies");field.setAccessible(true);
  field.set(target,Arrays.asList(new RelatedFileAccessPolicy(){public boolean supports(String t){return true;}public Long authorize(String t,Long b,Long id,Long actor){return 7L;}}));
 }
 @After public void cleanup()throws Exception{f.cleanup();}
 PlatformTransactionManager manager(){return new AbstractPlatformTransactionManager(){
  protected Object doGetTransaction(){return new Object();}protected void doBegin(Object tx,TransactionDefinition d){}protected void doCommit(DefaultTransactionStatus s){if(commitFails)throw new TransactionSystemException("injected commit failure");}protected void doRollback(DefaultTransactionStatus s){}
 };}
 RelatedFileReadService proxy(PlatformTransactionManager manager){ProxyFactory p=new ProxyFactory(target);p.setProxyTargetClass(true);p.addAdvice(new TransactionInterceptor(manager,new AnnotationTransactionAttributeSource()));return (RelatedFileReadService)p.getProxy();}
 @Test public void commitFailureClosesStreamBeforeCallerReceivesHandle()throws Exception{commitFails=true;try{proxy(manager()).readRelatedFile("QUESTION",1L,f.file.getId());fail();}catch(TransactionSystemException expected){}assertEquals(1,stream.closes);}
 @Test public void successTransfersStreamOwnershipToCaller()throws Exception{RelatedFileContent result=proxy(manager()).readRelatedFile("QUESTION",1L,f.file.getId());assertEquals(0,stream.closes);assertEquals(1,result.getStream().read());result.close();result.close();assertEquals(1,stream.closes);}
 @Test public void outerRollbackClosesUnreturnedOrAbandonedHandle()throws Exception{
  PlatformTransactionManager manager=manager();try{new TransactionTemplate(manager).execute(s->{try{target.readRelatedFile("QUESTION",1L,f.file.getId());}catch(IOException e){throw new RuntimeException(e);}throw new IllegalStateException("outer observation rollback");});fail();}catch(IllegalStateException expected){}assertEquals(1,stream.closes);
 }
 @Test public void callerCloseAndLaterRollbackAreIdempotent()throws Exception{
  try{new TransactionTemplate(manager()).execute(s->{try(RelatedFileContent c=target.readRelatedFile("QUESTION",1L,f.file.getId())){assertEquals(1,c.getStream().read());}catch(IOException e){throw new RuntimeException(e);}throw new IllegalStateException("rollback after close");});fail();}catch(IllegalStateException expected){}assertEquals(1,stream.closes);
 }
}
