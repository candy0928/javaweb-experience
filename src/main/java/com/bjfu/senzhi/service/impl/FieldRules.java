package com.bjfu.senzhi.service.impl;
import com.bjfu.senzhi.exception.BizException;
import java.util.*;
/** 9态唯一迁移图；服务层另做角色、归属、材料与事务校验。 */
public final class FieldRules {
    private static final Map<String,String> EDGES=new LinkedHashMap<>();
    static {
    	//publish：把计划变成可执行的计划，校验几何与材料，写快照，但不指定人
    	//assgin：把可执行计划落实到具体执行人
        edge("DRAFT","publish","UNASSIGNED");edge("UNASSIGNED","assign","PUBLISHED");
        edge("PUBLISHED","accept","STARTED");edge("PUBLISHED","refuse","UNASSIGNED");
        edge("STARTED","start","EXECUTING");edge("EXECUTING","submit","SUBMITTED");
        edge("SUBMITTED","return","CORRECTING");edge("CORRECTING","submit","SUBMITTED");
        edge("SUBMITTED","pass","COMPLETED");
        for(String s:Arrays.asList("DRAFT","UNASSIGNED","PUBLISHED","STARTED"))edge(s,"cancel","CANCELLED");
        for(String s:Arrays.asList("UNASSIGNED","PUBLISHED","STARTED"))edge(s,"reopen","DRAFT");
    }
    private static void edge(String from,String action,String to){EDGES.put(from+":"+action,to);}
    public static String next(String from,String action){
        String to=EDGES.get(from+":"+action);
        if(to==null)throw new BizException(409,"当前状态不允许该操作，请刷新任务");return to;
    }
    public static boolean executorAction(String action){return Arrays.asList("accept","refuse","start","submit").contains(action);}
    public static boolean canAddObservationMedia(String observationStatus, boolean taskObservation){
        return "DRAFT".equals(observationStatus) || "CORRECTING".equals(observationStatus)
                || (taskObservation && "SUBMITTED".equals(observationStatus));
    }
    public static String checkResult(double distance,double radius,double accuracy,double maxAccuracy,boolean inside,String source){
        if(!"GPS".equals(source))return "MANUAL_EXCEPTION";
        if(accuracy>maxAccuracy)return "ACCURACY_LOW";
        return inside&&distance<=radius?"ARRIVED":"OUT_OF_RANGE";
    }
    public static String csv(Object value){
        String s=value==null?"":String.valueOf(value);
        // 包括制表符、换行和前导空格后的公式，避免Excel公式注入。
        if(s.matches("(?s)^\\s*[=+@-].*")||s.startsWith("\t")||s.startsWith("\r")||s.startsWith("\n"))s="'"+s;
        return "\""+s.replace("\"","\"\"")+"\"";
    }
}
