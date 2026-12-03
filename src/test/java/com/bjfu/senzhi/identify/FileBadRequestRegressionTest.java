package com.bjfu.senzhi.identify;
import org.junit.*;import static org.junit.Assert.*;
import org.springframework.web.method.annotation.ExceptionHandlerMethodResolver;
import org.springframework.beans.TypeMismatchException;import org.springframework.http.ResponseEntity;
import com.bjfu.senzhi.controller.identify.IdentifyFileController;import com.bjfu.senzhi.dto.Result;
public class FileBadRequestRegressionTest {
 @Test public void localTypeMismatchHandlerReturns400RatherThanCatchAll500()throws Exception{
  IdentifyFileControllerTest f=new IdentifyFileControllerTest();f.setup();try{
   Exception error=new TypeMismatchException("abc",Integer.class);
   java.lang.reflect.Method method=new ExceptionHandlerMethodResolver(IdentifyFileController.class).resolveMethod(error);
   assertEquals("badRequest",method.getName());
   ResponseEntity<?> result=(ResponseEntity<?>)method.invoke(f.controller,error,f.request(7L,new byte[0],true));
   assertEquals(400,result.getStatusCodeValue());assertEquals(400,((Result<?>)result.getBody()).getCode());
  }finally{f.clean();}
 }
 @Test public void unrelatedFailureStillReturns500()throws Exception{
  java.lang.reflect.Method method=new ExceptionHandlerMethodResolver(IdentifyFileController.class).resolveMethod(new IllegalStateException("test"));assertEquals("failure",method.getName());
 }
}
