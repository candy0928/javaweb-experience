package com.bjfu.senzhi.identify;
import org.junit.*;import static org.junit.Assert.*;import com.bjfu.senzhi.service.*;import com.bjfu.senzhi.service.identify.*;import com.bjfu.senzhi.entity.*;import com.bjfu.senzhi.entity.identify.FileInfo;import com.bjfu.senzhi.dto.*;import com.fasterxml.jackson.databind.*;import java.lang.reflect.Proxy;import java.util.*;
public class IdentifyDemoSpeciesTest {
 Species species;IdentifyDemoSpecies demo;boolean unavailable;String sha;
 @Before public void setup()throws Exception{JsonNode row=new ObjectMapper().readTree(getClass().getResourceAsStream("/identify/demo-samples.json")).get(0);sha=row.get("sha256").asText();species=new Species();species.setId(987654L);species.setNameLatin(row.get("scientific_name").asText());species.setCategory(row.get("category").asText());species.setDeleted(0);species.setAuditStatus("APPROVED");SpeciesService service=(SpeciesService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{SpeciesService.class},(o,m,a)->{if(unavailable)throw new IllegalStateException("unavailable");if(m.getName().equals("page"))return new PageResult<>(1,1,100,Arrays.asList(species));if(m.getName().equals("detail"))return species;return null;});demo=new IdentifyDemoSpecies(service);}
 FileInfo file(String hash){FileInfo f=new FileInfo();f.setSha256(hash);return f;}
 @Test public void resolvesCurrentEnvironmentIdFromLatinName(){assertEquals(Long.valueOf(987654),demo.match(file(sha),"PLANT_ID").getId());}
 @Test public void officialPublicProjectionMayOmitDeleted(){species.setDeleted(null);assertNotNull(demo.match(file(sha),"PLANT_ID"));}
 @Test public void wrongCategoryUnknownInsteadOfRandomSpecies(){assertNull(demo.match(file(sha),"ANIMAL_ID"));}
 @Test public void unknownBytesRemainUnknown(){assertNull(demo.match(file("unmapped"),"PLANT_ID"));}
 @Test public void unpublishedSpeciesRejected(){species.setAuditStatus("PENDING");assertNull(demo.match(file(sha),"PLANT_ID"));}
 @Test public void deletedSpeciesRejected(){species.setDeleted(1);assertNull(demo.match(file(sha),"PLANT_ID"));}
 @Test public void missingSpeciesServiceGracefullyDegrades(){unavailable=true;assertNull(demo.match(file(sha),"PLANT_ID"));}
}
