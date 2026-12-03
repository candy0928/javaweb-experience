package com.bjfu.senzhi.service.impl;
import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.mapper.FieldReferenceMapper;
import com.bjfu.senzhi.entity.Observation;
import com.bjfu.senzhi.exception.BizException;
import com.fasterxml.jackson.databind.*;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.*;
/** 12/2真实区域、成员和物种适配。媒体样本关联未交付时明确拒绝，不伪造材料。 */
@Service
public class FieldReferenceIntegration implements FieldIntegration {
 @Autowired private FieldReferenceMapper db;
 @Autowired private RoleService roles;
 @Autowired private com.bjfu.senzhi.service.identify.IdentifyFileService files;
 @Autowired @org.springframework.beans.factory.annotation.Qualifier("observationAccessPolicy") private org.springframework.beans.factory.ObjectProvider<com.bjfu.senzhi.service.identify.BizAccessPolicy> access;
 private final ObjectMapper json=new ObjectMapper();
 public List<Long> managedOrganizations(Long actor){return roles.hasRole(actor,"ORG_MANAGER")?db.organizations(actor):Collections.<Long>emptyList();}
 public List<Long> executableAreas(Long actor){return roles.hasRole(actor,"FIELD_WORKER")?db.areas(actor):Collections.<Long>emptyList();}
 public boolean mayExecute(Long user,Long org,Long area){return user!=null&&org!=null&&area!=null&&roles.hasRole(user,"FIELD_WORKER")&&db.member(user,org,area)>0;}
 public Area area(Long id,Long site,Long project,Long actor){
  Map<String,Object> row=db.area(id,project);if(row==null)return null;
  Long org=((Number)row.get("orgId")).longValue();
  if(!roles.hasRole(actor,"SUPER_ADMIN")&&!db.organizations(actor).contains(org))throw new BizException(403,"不在作业区所属单位内");
  if(site!=null&&db.site(site,id)==0)throw new BizException(422,"样点不属于该作业区");
  Area a=new Area();a.orgId=org;a.active="ACTIVE".equals(row.get("areaStatus"));a.version=String.valueOf(row.get("versionNo"));
  try {
   if("CIRCLE".equals(row.get("boundaryType"))) {
    double lon=((Number)row.get("longitude")).doubleValue(),lat=((Number)row.get("latitude")).doubleValue(),radius=((Number)row.get("radius")).doubleValue();
    FieldGeometry.coordinate(lon,lat);if(radius<=0||radius>100000||Math.abs(lat)>80)throw new IllegalArgumentException();
    List<double[]> ring=new ArrayList<>();double angular=radius*0.999/6371008.8,phi=Math.toRadians(lat),lam=Math.toRadians(lon);
    for(int k=0;k<72;k++){double theta=2*Math.PI*k/72,p=Math.asin(Math.sin(phi)*Math.cos(angular)+Math.cos(phi)*Math.sin(angular)*Math.cos(theta));double l=lam+Math.atan2(Math.sin(theta)*Math.sin(angular)*Math.cos(phi),Math.cos(angular)-Math.sin(phi)*Math.sin(p));ring.add(new double[]{Math.toDegrees(l),Math.toDegrees(p)});}ring.add(ring.get(0));a.boundaryJson=json.writeValueAsString(ring);
   } else {
    JsonNode g=json.readTree(String.valueOf(row.get("boundaryGeojson")));
    if(!"Polygon".equals(g.path("type").asText())||g.path("coordinates").size()!=1)throw new IllegalArgumentException();
    a.boundaryJson=g.path("coordinates").get(0).toString();
   }
   FieldGeometry.points(a.boundaryJson,true);return a;
  }catch(Exception ex){throw new BizException(422,"区域边界无效或包含暂不支持的内环，请联系区域负责人");}
 }
 public boolean speciesExists(Long id){return id!=null&&db.speciesTable()>0&&db.species(id)>0;}
 public List<Map<String,Object>> speciesOptions(){return db.speciesTable()>0?db.speciesOptions():Collections.<Map<String,Object>>emptyList();}
 public List<Map<String,Object>> workers(Long org){List<Map<String,Object>> result=new ArrayList<>();for(Map<String,Object> w:db.workers(org))if(roles.hasRole(((Number)w.get("id")).longValue(),"FIELD_WORKER"))result.add(w);return result;}
 public Media media(List<Observation> observations){
  Media m=new Media();Set<Long> seen=new HashSet<>();Long actor=com.bjfu.senzhi.util.CurrentUser.id();
  for(Observation o:observations){
   if(!access.getObject().canRead(actor,"OBSERVATION",o.getId()))throw new BizException(404,"观察附件不存在或不可访问");
   for(Map<String,Object> row:db.observationFiles(o.getId())){
    Long id=((Number)row.get("fileId")).longValue();if(!seen.add(id))continue;
    Map<String,Object> item=new LinkedHashMap<>(row);item.put("previewPath","/api/file/biz/OBSERVATION/"+o.getId()+"/content?fileId="+id);
    m.items.add(item);if("IMAGE".equals(row.get("mediaType")))m.images++;else if("AUDIO".equals(row.get("mediaType")))m.audio++;
   }
  }return m;
 }
 public boolean maySaveIdentification(Long id,Long actor){throw new BizException(409,"识别结果转存接口尚待确认");}
 public void attach(Observation o,List<Long> ids,Long actor){
  if(!actor.equals(o.getUserId()))throw new BizException(403,"只能绑定本人观察附件");
  for(Long id:new TreeSet<Long>(ids))files.bind(id,"OBSERVATION",o.getId(),actor);
 }
 public Long upload(Observation o,java.io.InputStream content,long size,String name,String type,Long actor){
  try{
   String mime=name.toLowerCase(java.util.Locale.ROOT).endsWith(".png")?"image/png":name.toLowerCase(java.util.Locale.ROOT).endsWith(".wav")?"audio/wav":"AUDIO".equals(type)?"audio/mpeg":"image/jpeg";
   com.bjfu.senzhi.dto.identify.FileView file=files.upload(actor,name,mime,content,size);
   if(!type.equals(file.getMediaType()))throw new BizException(422,"文件类型与选择不一致");
   attach(o,Collections.singletonList(file.getFileId()),actor);return file.getFileId();
  }catch(java.io.IOException e){throw new BizException(500,"附件写入失败，请重试");}
 }
}
