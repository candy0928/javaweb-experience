package com.bjfu.senzhi.identify;
import org.junit.*;import static org.junit.Assert.*;import java.util.*;import java.math.BigDecimal;import java.lang.reflect.Proxy;import com.fasterxml.jackson.databind.*;import com.bjfu.senzhi.service.*;import com.bjfu.senzhi.service.identify.*;import com.bjfu.senzhi.dto.*;import com.bjfu.senzhi.entity.Species;
/** Pure in-memory fixtures only: no Spring context, JDBC, network or database writes. */
public class IdentifySimulatedConfidenceTest {
 private IdentifyPagesTest fixture;
 @Before public void setup(){fixture=new IdentifyPagesTest();fixture.setup();}
 @After public void clean(){fixture.clean();}
 private void sample(String latin)throws Exception{
  JsonNode rows=new ObjectMapper().readTree(getClass().getResourceAsStream("/identify/demo-samples.json"));JsonNode chosen=null;for(JsonNode r:rows)if(latin.equals(r.path("scientific_name").asText()))chosen=r;assertNotNull(chosen);
  Species sp=new Species();sp.setId(987654L);sp.setNameLatin(latin);sp.setCategory(chosen.path("category").asText());sp.setAuditStatus("APPROVED");sp.setDeleted(0);
  SpeciesService service=(SpeciesService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{SpeciesService.class},(o,m,a)->m.getName().equals("detail")?sp:m.getName().equals("page")?new PageResult<>(1,1,100,Arrays.asList(sp)):null);
  ObservationIndividualCreationTest.set(fixture.page,"demo",new IdentifyDemoSpecies(service));fixture.f.files.rows.get(1L).setSha256(chosen.path("sha256").asText());
 }
 private BigDecimal run(String type){Long id=fixture.page.create(type,1L);Map row=(Map)((List)fixture.page.detail(id).get("results")).get(0);assertEquals(Long.valueOf(987654),row.get("speciesId"));assertEquals("SIMULATED",row.get("source"));return (BigDecimal)row.get("score");}
 @Test public void falconRepeatPreservesFixedPersistedProjection()throws Exception{sample("Falco tinnunculus");BigDecimal first=run("ANIMAL_ID");assertEquals(0,new BigDecimal("0.9500").compareTo(first));assertEquals(first,run("ANIMAL_ID"));assertEquals(2,fixture.f.db.results.size());}
 @Test public void ginkgoRepeatPreservesFixedPersistedProjection()throws Exception{sample("Ginkgo biloba");assertEquals(0,new BigDecimal("0.9500").compareTo(run("PLANT_ID")));assertEquals(run("PLANT_ID"),run("PLANT_ID"));}
 @Test public void unknownKeepsExistingZeroStoragePlaceholderAndNoSpecies()throws Exception{sample("Ginkgo biloba");fixture.f.files.rows.get(1L).setSha256("unmapped");Long id=fixture.page.create("PLANT_ID",1L);Map row=(Map)((List)fixture.page.detail(id).get("results")).get(0);assertNull(row.get("speciesId"));assertEquals(0,((BigDecimal)row.get("score")).signum());assertFalse((Boolean)row.get("canTransferObservation"));assertEquals(1,fixture.page.history(null).getTotal());}
}
