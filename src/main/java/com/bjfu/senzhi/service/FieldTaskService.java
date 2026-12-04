package com.bjfu.senzhi.service;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.dto.*;
import java.util.*;

public interface FieldTaskService extends ObservationService {
    void unbindObservationFile(Long id, Long fileId, Long actorId);
    PageResult<FieldTask> page(PageQuery query, Map<String,Object> filter, Long actor);
    List<Map<String,Object>> statistics(Map<String,Object> filter, Long actor);
    List<FieldTask> exportTasks(Map<String,Object> filter, Long actor);
    FieldTask get(Long id, Long actor);
    Map<String,Object> detail(Long id, Long actor);
    Map<String,Object> pageDetail(Long id, Map<String,Integer> pages, Long actor);
    Long revise(Long id, String reason, Long actor);
    Long saveDraft(Long id, FieldTask input, Long actor);
    void savePoint(Long taskId, TaskPlanPoint input, Long actor);
    void saveLine(Long taskId, TaskPlanLine input, Long actor);
    void removePlanItem(Long taskId, Long itemId, boolean line, Long actor);
    void action(Long id, String action, Long executor, String reason, int version, Long actor);
    Long check(Long id, PointCheck input, Long actor);
    void approveException(Long checkId, String reason, Long actor);
    Long flight(Long taskId, Long flightId, String action, String flightNo, String notes, String reason, Long actor);
    void deleteOne(Long id, Long actor);
    Map<String,Object> dependencies();
    PageResult<Observation> observations(PageQuery query, Long actor);
    PageResult<Observation> observations(PageQuery query, String keyword, Long actor);
    void deleteObservation(Long id, Long actor);
    Long uploadMedia(Long observationId, java.io.InputStream content, long size, String filename, String mediaType, Long actor);
    FieldIntegration.Media observationMedia(Long id, Long actor);
}
