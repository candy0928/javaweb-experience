package com.bjfu.senzhi.service.identify;
import com.bjfu.senzhi.service.SpeciesService;import com.bjfu.senzhi.entity.Species;import com.bjfu.senzhi.entity.identify.FileInfo;import com.bjfu.senzhi.dto.PageQuery;import com.fasterxml.jackson.databind.*;import java.io.*;import java.util.*;import org.springframework.stereotype.Service;import org.springframework.beans.factory.annotation.Autowired;
/** 只按原始素材SHA匹配预设学名，由成员4Service解析当前环境ID；不是图像模型。 */
@Service
public class IdentifyDemoSpecies {
 private final SpeciesService species;private final JsonNode samples;
 @Autowired public IdentifyDemoSpecies(SpeciesService species)throws IOException{this.species=species;try(InputStream in=getClass().getResourceAsStream("/identify/demo-samples.json")){if(in==null)throw new IOException("Missing demo manifest");samples=new ObjectMapper().readTree(in);}}
 public Species match(FileInfo file,String type){String category="ANIMAL_ID".equals(type)?"ANIMAL":"PLANT";
  for(JsonNode row:samples)if(row.path("sha256").asText().equals(file.getSha256())&&category.equals(row.path("category").asText())){
   try{Species match=null;for(Species s:species.page(row.path("scientific_name").asText(),category,null,new PageQuery(1,100)).getList())if(row.path("scientific_name").asText().equals(s.getNameLatin())){if(match!=null)return null;match=s;}return match==null?null:valid(match.getId(),category);}catch(RuntimeException unavailable){return null;}
  }return null;
 }
 // detail()已强制过滤deleted=0；公开DTO投影未返回deleted列时允许null，不绕过正式Service。
 public Species valid(Long id,String category){if(id==null)return null;try{Species s=species.detail(id);return s!=null&&"APPROVED".equals(s.getAuditStatus())&&(s.getDeleted()==null||Integer.valueOf(0).equals(s.getDeleted()))&&(category==null||category.equals(s.getCategory()))?s:null;}catch(RuntimeException unavailable){return null;}}
}
