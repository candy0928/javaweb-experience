package com.bjfu.senzhi.identify;
import org.junit.Test;import com.bjfu.senzhi.service.identify.IdentifySpecialService;import com.bjfu.senzhi.exception.BizException;import com.fasterxml.jackson.databind.ObjectMapper;import static org.junit.Assert.*;
public class IdentifySpecialValidationTest {
 @Test public void validNormalizedBoxes()throws Exception{IdentifySpecialService.validateBoxes(1,new ObjectMapper().readTree("[[0,0,1,1]]"));}
 @Test public void zeroTargetsAllowed()throws Exception{IdentifySpecialService.validateBoxes(0,new ObjectMapper().readTree("[]"));}
 @Test public void mismatchedCountsRejected()throws Exception{try{IdentifySpecialService.validateBoxes(2,new ObjectMapper().readTree("[[0,0,1,1]]"));fail();}catch(BizException e){assertEquals(422,e.getCode());}}
 @Test public void outOfBoundsRejected()throws Exception{try{IdentifySpecialService.validateBoxes(1,new ObjectMapper().readTree("[[0,0,2,1]]"));fail();}catch(BizException e){assertEquals(422,e.getCode());}}
 @Test public void negativeOrReversedRejected()throws Exception{for(String s:new String[]{"[[1,0,0,1]]","[[0,-1,1,1]]","[[0,0,0,0]]"})try{IdentifySpecialService.validateBoxes(1,new ObjectMapper().readTree(s));fail();}catch(BizException e){assertEquals(422,e.getCode());}}
}
