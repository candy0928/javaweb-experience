package com.bjfu.senzhi.dto.identify;
/** 现场输入：没有orgId、areaId、individualCode或操作人。 */
public class ObservationIndividualInput {
 private String name,features; private Long speciesId;
 public String getName(){return name;} public void setName(String v){name=v;}
 public String getFeatures(){return features;} public void setFeatures(String v){features=v;}
 public Long getSpeciesId(){return speciesId;} public void setSpeciesId(Long v){speciesId=v;}
}
