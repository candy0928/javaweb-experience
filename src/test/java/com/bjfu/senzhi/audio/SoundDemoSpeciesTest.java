package com.bjfu.senzhi.audio;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.Species;
import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.service.SpeciesService;
import com.bjfu.senzhi.service.audio.SoundDemoSpecies;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public class SoundDemoSpeciesTest {
    private Species bird;
    private FileInfo file;
    private boolean duplicate, unavailable;
    private SoundDemoSpecies demo;
    @Before public void setup() throws Exception {
        bird=new Species();bird.setId(727L);bird.setNameCn("大山雀");bird.setNameLatin("Parus minor");bird.setCategory("ANIMAL");bird.setAuditStatus("APPROVED");bird.setDeleted(0);
        file=new FileInfo();file.setMediaType("AUDIO");file.setOriginalName("renamed.mp3");file.setSha256("A47128EC80BF1A66D2463A305D8BB997ED1E22E7CB50543843BBB0A8E22A55F1");
        SpeciesService species=(SpeciesService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{SpeciesService.class},(p,m,a)->{
            if(unavailable)throw new IllegalStateException("unavailable");
            if(m.getName().equals("page")){assertEquals("Parus minor",a[0]);assertEquals("ANIMAL",a[1]);return PageResult.of(duplicate?2:1,(PageQuery)a[3],duplicate?Arrays.asList(bird,bird):Collections.singletonList(bird));}
            if(m.getName().equals("detail")){assertEquals(Long.valueOf(727),a[0]);return bird;}
            throw new UnsupportedOperationException(m.getName());
        });
        demo=new SoundDemoSpecies(species);
    }
    @Test public void originalBytesMatchAfterRenameAndResolveCurrentSpeciesId(){assertEquals(Long.valueOf(727),demo.match(file).getId());}
    @Test public void matchingFilenameCannotMakeUnknownBytesMatch(){file.setOriginalName("14_Parus_minor_XC1088253.mp3");file.setSha256("unknown");assertNull(demo.match(file));}
    @Test public void pendingDeletedOrWrongCategorySpeciesIsNotReturned(){bird.setAuditStatus("PENDING");assertNull(demo.match(file));bird.setAuditStatus("APPROVED");bird.setDeleted(1);assertNull(demo.match(file));bird.setDeleted(0);bird.setCategory("PLANT");assertNull(demo.match(file));}
    @Test public void ambiguousSpeciesOrUnavailableServiceRemainsUnknown(){duplicate=true;assertNull(demo.match(file));duplicate=false;unavailable=true;assertNull(demo.match(file));}
    @Test public void partialLatinNameAndImageMetadataDoNotMatch(){bird.setNameLatin("Parus minor extra");assertNull(demo.match(file));bird.setNameLatin("Parus minor");file.setMediaType("IMAGE");assertNull(demo.match(file));}
    @Test public void syntheticFailureSampleIsMatchedByBytesRatherThanFilename(){
        assertFalse(demo.isFailureSample(file));
        file.setSha256("55818331141d97a3ae7187c210720d451e6feeec524d844cc67b2034f997ac04");
        assertTrue(demo.isFailureSample(file));assertNull(demo.match(file));
        file.setMediaType("IMAGE");assertFalse(demo.isFailureSample(file));
    }
}
