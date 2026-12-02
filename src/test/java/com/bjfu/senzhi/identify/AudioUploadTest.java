package com.bjfu.senzhi.identify;

import com.bjfu.senzhi.controller.identify.IdentifyFileController;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.dto.identify.FileView;
import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.identify.*;
import com.bjfu.senzhi.service.impl.identify.IdentifyFileServiceImpl;
import org.junit.*;
import org.springframework.http.ResponseEntity;
import javax.servlet.http.*;
import javax.sound.sampled.*;
import java.io.*;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

/** 真实multipart解析、Service和磁盘；Mapper替身，不代表MySQL验收。 */
public class AudioUploadTest {
    IdentifyFileControllerTest http;
    IdentifyFileServiceImpl service;
    @Before public void setup() throws Exception {
        http=new IdentifyFileControllerTest();http.setup();
        service=new IdentifyFileServiceImpl(http.mapper,new LocalImageStorage(http.directory,LocalImageStorage.MAX_IMAGE_BYTES));
        http.controller=new IdentifyFileController(service);
    }
    @After public void cleanup() throws Exception { http.clean(); }
    // MP3仅为原创ID3协议夹具，不保证可播放；本接口明确不做音频解码。
    static byte[] mp3(int size) {byte[] b=new byte[Math.max(10,size)];b[0]='I';b[1]='D';b[2]='3';b[3]=4;return b;}
    static byte[] wav() throws Exception {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        AudioFormat format=new AudioFormat(8000,16,1,true,false);
        try(AudioInputStream in=new AudioInputStream(new ByteArrayInputStream(new byte[1600]),format,800)) {AudioSystem.write(in,AudioFileFormat.Type.WAVE,out);}
        return out.toByteArray();
    }
    FileView upload(String name,String mime,byte[] b) throws Exception {
        return http.upload(http.request(7L,IdentifyFileControllerTest.multipart("file",name,mime,b),true)).getData();
    }
    void reject(int code,String name,String mime,byte[] b) throws Exception {http.reject(code,()->upload(name,mime,b));assertTrue(http.mapper.rows.isEmpty());}
    @Test public void jpegExtensionStillUsesOriginalImageDecoder() throws Exception {
        FileView view=upload("photo.jpeg","image/jpeg",M2ImageFixtures.image("jpg",0));
        assertEquals("IMAGE",view.getMediaType());assertEquals("image/jpeg",view.getFileType());assertNotNull(view.getImageWidth());
    }
    @Test public void audioSignaturesCannotBeSwappedBetweenExtensions() throws Exception {
        reject(415,"wrong.mp3","audio/mpeg",wav());reject(415,"wrong.wav","audio/wav",mp3(100));
    }
    @Test public void mp3MetadataUuidAndOwnedBytes() throws Exception {
        byte[] b=mp3(100);FileView view=upload("原创.mp3","audio/mpeg",b);
        assertEquals("AUDIO",view.getMediaType());assertEquals("audio/mpeg",view.getFileType());assertNotNull(view.getFileId());
        FileInfo f=service.metadataMine(7L,view.getFileId());assertNull(f.getImageWidth());assertNull(f.getImageHeight());
        assertTrue(f.getServerName().matches("[0-9a-f-]{36}\\.mp3"));assertFalse(f.getServerPath().contains("原创"));
        try(InputStream in=service.openMine(7L,view.getFileId())) {byte[] actual=new byte[b.length];new DataInputStream(in).readFully(actual);assertArrayEquals(b,actual);}
    }
    @Test public void pcmWavWithRiffAndWaveAccepted() throws Exception {FileView f=upload("silence.wav","audio/wav",wav());assertEquals("AUDIO",f.getMediaType());assertEquals("audio/wav",f.getFileType());}
    @Test public void wavAliasNormalizesMime() throws Exception {assertEquals("audio/wav",upload("x.wav","audio/x-wav",wav()).getFileType());}
    @Test public void exact10MiBAccepted() throws Exception {assertEquals(Long.valueOf(AudioUploadValidator.MAX_BYTES),upload("limit.mp3","audio/mpeg",mp3((int)AudioUploadValidator.MAX_BYTES)).getFileSize());}
    @Test public void below10MiBAccepted() throws Exception {assertEquals(Long.valueOf(AudioUploadValidator.MAX_BYTES-1),upload("limit.mp3","audio/mpeg",mp3((int)AudioUploadValidator.MAX_BYTES-1)).getFileSize());}
    @Test public void wavAtExact10MiBAccepted() throws Exception {byte[] b=Arrays.copyOf(wav(),(int)AudioUploadValidator.MAX_BYTES);assertEquals("AUDIO",upload("limit.wav","audio/wav",b).getMediaType());}
    @Test public void over10MiBHasRealHttp413AndAudioMessage() throws Exception {
        HttpServletRequest r=http.request(7L,IdentifyFileControllerTest.multipart("file","large.mp3","audio/mpeg",mp3((int)AudioUploadValidator.MAX_BYTES+1)),true);
        try{http.upload(r);fail();}catch(BizException e){ResponseEntity<?> response=(ResponseEntity<?>)http.controller.business(e,r);assertEquals(413,response.getStatusCodeValue());assertEquals(AudioUploadValidator.SIZE_MESSAGE,((Result<?>)response.getBody()).getMessage());}
        assertTrue(http.mapper.rows.isEmpty());
    }
    @Test public void wavOverLimitRejected() throws Exception {reject(413,"large.wav","audio/wav",Arrays.copyOf(wav(),(int)AudioUploadValidator.MAX_BYTES+1));}
    @Test public void mp3WrongMimeRejected() throws Exception {reject(415,"x.mp3","audio/wav",mp3(100));}
    @Test public void wavWrongMimeRejected() throws Exception {reject(415,"x.wav","audio/mpeg",wav());}
    @Test public void fakeMp3Rejected() throws Exception {reject(415,"x.mp3","audio/mpeg",new byte[20]);}
    @Test public void fakeWavWaveMarkerRejected() throws Exception {byte[] b=wav();b[8]='X';reject(415,"x.wav","audio/wav",b);}
    @Test public void fakeWavRiffMarkerRejected() throws Exception {byte[] b=wav();b[0]='X';reject(415,"x.wav","audio/wav",b);}
    @Test public void truncatedHeadersRejected() throws Exception {reject(415,"x.mp3","audio/mpeg",new byte[]{'I','D'});reject(415,"x.wav","audio/wav",new byte[]{'R','I','F','F'});}
    @Test public void emptyRejected() throws Exception {reject(422,"x.mp3","audio/mpeg",new byte[0]);}
    @Test public void traversalRejectedByService() throws Exception {http.reject(422,()->service.upload(7L,"../x.mp3","audio/mpeg",new ByteArrayInputStream(mp3(20)),20));}
    @Test public void anonymousRejected() throws Exception {http.reject(401,()->http.upload(http.request(null,IdentifyFileControllerTest.multipart("file","x.mp3","audio/mpeg",mp3(20)),true)));}
    @Test public void audioCsrfRejected() throws Exception {http.reject(403,()->http.upload(http.request(7L,IdentifyFileControllerTest.multipart("file","x.mp3","audio/mpeg",mp3(20)),false)));}
    @Test public void ownersIsolated() throws Exception {Long id=upload("x.mp3","audio/mpeg",mp3(20)).getFileId();IdentifyFileServiceTest.login(8L);http.reject(404,()->service.openMine(8L,id));assertEquals(0,service.pageMine(8L,null).getTotal());}
    @Test public void databaseFailureRemovesSavedAudio() throws Exception {http.mapper.failInsert=true;try{upload("x.wav","audio/wav",wav());fail();}catch(IllegalStateException expected){}try(java.util.stream.Stream<Path> paths=Files.walk(http.directory)){assertEquals(0,paths.filter(Files::isRegularFile).count());}}
    @Test public void serviceAndActualStreamIndependentlyEnforceAudioLimit() throws Exception {
        http.reject(413,()->service.upload(7L,"x.mp3","audio/mpeg",new ByteArrayInputStream(new byte[0]),AudioUploadValidator.MAX_BYTES+1));
        LocalImageStorage storage=new LocalImageStorage(http.directory,LocalImageStorage.MAX_IMAGE_BYTES);
        http.reject(413,()->storage.store(new ByteArrayInputStream(mp3((int)AudioUploadValidator.MAX_BYTES+1)),"x.mp3","audio/mpeg",-1));
    }
    @Test public void ownedAudioContentEndpointUsesSafeMime() throws Exception {
        Long id=upload("x.wav","audio/wav",wav()).getFileId();ByteArrayOutputStream bytes=new ByteArrayOutputStream();Map<String,Object> headers=new HashMap<>();
        HttpServletResponse response=(HttpServletResponse)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{HttpServletResponse.class},(o,m,a)->{
            if(m.getName().equals("setContentType")){headers.put("type",a[0]);return null;}
            if(m.getName().equals("getOutputStream"))return new javax.servlet.ServletOutputStream(){public void write(int b){bytes.write(b);}public boolean isReady(){return true;}public void setWriteListener(javax.servlet.WriteListener l){}};
            return IdentifyFileControllerTest.defaultValue(m.getReturnType());
        });
        http.controller.content(id,IdentifyFileControllerTest.bind(http.request(7L,new byte[0],true)),response);assertEquals("audio/wav",headers.get("type"));assertArrayEquals(wav(),bytes.toByteArray());
        http.reject(404,()->http.controller.content(id,IdentifyFileControllerTest.bind(http.request(8L,new byte[0],true)),response));
    }
}
