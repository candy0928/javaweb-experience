package com.bjfu.senzhi.field;
import com.bjfu.senzhi.service.impl.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.util.StatusDict;
import org.junit.Test;
import static org.junit.Assert.*;

public class FieldRulesTest {
    @Test public void allNineStatesAndReturnLoop(){
        assertEquals(9,StatusDict.options(StatusDict.TASK).size());
        String s="DRAFT";String[] actions={"publish","assign","accept","start","submit","return","submit","pass"};
        for(String a:actions)s=FieldRules.next(s,a);assertEquals("COMPLETED",s);
        assertEquals("UNASSIGNED",FieldRules.next("PUBLISHED","refuse"));
        assertEquals("CANCELLED",FieldRules.next("STARTED","cancel"));
    }
    @Test(expected=BizException.class) public void cannotCancelExecuted(){FieldRules.next("EXECUTING","cancel");}
    @Test(expected=BizException.class) public void cannotSkipAcceptance(){FieldRules.next("EXECUTING","pass");}
    @Test(expected=BizException.class) public void completedImmutable(){FieldRules.next("COMPLETED","reopen");}
    @Test public void gpsClassificationAndDistance(){
        assertEquals(0,FieldGeometry.distance(116,40,116,40),0.001);
        assertEquals(111195,FieldGeometry.distance(0,0,0,1),2);
        assertEquals("ARRIVED",FieldRules.checkResult(50,50,20,20,true,"GPS"));
        assertEquals("OUT_OF_RANGE",FieldRules.checkResult(51,50,20,20,true,"GPS"));
        assertEquals("ACCURACY_LOW",FieldRules.checkResult(1,50,21,20,true,"GPS"));
        assertEquals("OUT_OF_RANGE",FieldRules.checkResult(1,50,10,20,false,"GPS"));
        assertEquals("MANUAL_EXCEPTION",FieldRules.checkResult(0,50,0,20,true,"SIMULATED"));
    }
    @Test(expected=BizException.class) public void nanRejected(){FieldGeometry.coordinate(Double.NaN,40d);}
    @Test(expected=BizException.class) public void selfIntersectionRejected(){FieldGeometry.points("[[0,0],[2,2],[0,2],[2,0],[0,0]]",true);}
    @Test(expected=BizException.class) public void concaveCrossingRejected(){
        FieldGeometry.contained(FieldGeometry.points("[[0,0],[3,0],[3,3],[2,3],[2,1],[1,1],[1,3],[0,3],[0,0]]",true),
                FieldGeometry.points("[[0.5,2],[2.5,2]]",false));
    }
    @Test public void boundaryIncluded(){assertTrue(FieldGeometry.inside(FieldGeometry.points("[[0,0],[1,0],[1,1],[0,1],[0,0]]",true),0,0.5));}
    @Test public void csvQuotesAndFormulaEscaped(){
        assertEquals("\"'=1+1\"",FieldRules.csv("=1+1"));
        assertEquals("\"'  @SUM(A1)\"",FieldRules.csv("  @SUM(A1)"));
        assertEquals("\"a,\"\"b\"\"\"",FieldRules.csv("a,\"b\""));
    }
}
