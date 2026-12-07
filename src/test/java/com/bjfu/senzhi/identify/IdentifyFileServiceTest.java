package com.bjfu.senzhi.identify;

import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.FileView;
import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.identify.IdentifyFileMapper;
import com.bjfu.senzhi.service.identify.LocalImageStorage;
import com.bjfu.senzhi.service.impl.identify.IdentifyFileServiceImpl;
import org.junit.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.transaction.*;
import org.springframework.transaction.support.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import static org.junit.Assert.*;

public class IdentifyFileServiceTest {
    static final Path BASE=Paths.get("D:/北林/学习/javaweb/课设/本地开发记录/2026-12-01/测试运行").toAbsolutePath().normalize();
    Path directory; LocalImageStorage storage; FakeMapper mapper; IdentifyFileServiceImpl service;
    @Before public void setup()throws Exception {
        login(7L);
        Files.createDirectories(BASE);directory=Files.createTempDirectory(BASE,"m2-upload-");
        storage=new LocalImageStorage(directory,10485760);mapper=new FakeMapper();service=new IdentifyFileServiceImpl(mapper,storage);
    }
    @After public void clean()throws Exception {
        RequestContextHolder.resetRequestAttributes();
        assertTrue(directory.toAbsolutePath().normalize().startsWith(BASE));
        try(Stream<Path> paths=Files.walk(directory)){for(Path p:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)Files.deleteIfExists(p);}
    }
    static void login(Long actor) { IdentifyFileControllerTest.bind(new IdentifyFileControllerTest().request(actor,new byte[0],true)); }
    FileView upload(Long actor,String name,byte[] data)throws Exception {return service.upload(actor,name,name.toLowerCase(Locale.ROOT).endsWith(".png")?"image/png":"image/jpeg",new ByteArrayInputStream(data),data.length);}
    long files()throws IOException {try(Stream<Path> paths=Files.walk(directory)){return paths.filter(Files::isRegularFile).count();}}
    interface Call {void run()throws Exception;}
    void rejected(int code,Call call)throws Exception {try{call.run();fail("Expected rejection");}catch(BizException e){assertEquals(code,e.getCode());}}
    @Test public void validJpegAndPngPersistRealBytesAndMetadata()throws Exception {
        for(String name:new String[]{"photo.JPG","photo.jpeg","leaf.png"}){
            byte[] bytes=M2ImageFixtures.image(name.endsWith("png")?"png":"jpeg",1);
            FileView result=upload(7L,name,bytes);FileInfo row=mapper.rows.get(result.getFileId());
            assertEquals(Long.valueOf(7),row.getUploaderId());assertEquals("PRIVATE",row.getAccessScope());assertEquals("IMAGE",row.getMediaType());
            assertTrue(row.getServerName().matches("[0-9a-f-]{36}\\.(jpg|png)"));
            assertTrue(row.getSha256().matches("[0-9a-f]{64}"));assertEquals(Integer.valueOf(160),row.getImageWidth());
            assertArrayEquals(bytes,Files.readAllBytes(storage.ownedPath(row)));
        }
        assertEquals(3,files());
    }
    @Test public void rejectsFakeMimeIndependentOfExtension()throws Exception {rejected(415,()->upload(7L,"fake.jpg","hello".getBytes("UTF-8")));assertEquals(0,files());assertTrue(mapper.rows.isEmpty());}
    @Test public void rejectsFormatExtensionMismatch()throws Exception {rejected(415,()->upload(7L,"fake.jpg",M2ImageFixtures.image("png",0)));assertEquals(0,files());}
    @Test public void rejectsCorruptPngAndCleansTemporaryFile()throws Exception {rejected(415,()->upload(7L,"broken.png",new byte[]{(byte)137,80,78,71,13,10,26,10,0,0,0}));assertEquals(0,files());}
    @Test public void rejectsEmptyFile()throws Exception {rejected(422,()->upload(7L,"empty.png",new byte[0]));assertEquals(0,files());}
    @Test public void enforcesDeclaredAndActualByteLimit()throws Exception {
        LocalImageStorage small=new LocalImageStorage(directory,32);
        rejected(413,()->small.store(new ByteArrayInputStream(new byte[33]),"x.png","image/png",33));
        rejected(413,()->small.store(new ByteArrayInputStream(new byte[33]),"x.png","image/png",-1));assertEquals(0,files());
    }
    @Test public void rejectsIncompleteTransmission()throws Exception {byte[] bytes=M2ImageFixtures.image("png",0);rejected(422,()->storage.store(new ByteArrayInputStream(bytes),"x.png","image/png",bytes.length+1));assertEquals(0,files());}
    @Test public void preventsTraversalAndAbsoluteNames()throws Exception {
        byte[] b=M2ImageFixtures.image("png",0);
        for(String name:new String[]{"../x.png","..\\x.png","C:x.png","folder/x.png","folder\\x.png","x"+(char)0+".png"})rejected(422,()->upload(7L,name,b));
        assertEquals(0,files());
    }
    @Test public void repositoryAndWebappsRootsAreRejected(){
        try{new LocalImageStorage(Paths.get(System.getProperty("user.dir")).resolve("uploads"),10);fail();}catch(IllegalArgumentException expected){}
        try{new LocalImageStorage(directory.resolve("webapps/uploads"),10);fail();}catch(IllegalArgumentException expected){}
    }
    @Test public void unauthenticatedCannotWriteOrRead()throws Exception {
        rejected(401,()->upload(null,"x.png",M2ImageFixtures.image("png",0)));
        rejected(401,()->service.pageMine(null,new PageQuery()));rejected(401,()->service.metadataMine(null,1L));
        assertEquals(0,files());assertEquals(0,mapper.insertCalls);
    }
    @Test public void interruptedInputCleansPartWithoutDeletingOtherUploads()throws Exception {
        upload(7L,"existing.png",M2ImageFixtures.image("png",0));
        InputStream interrupted=new InputStream(){int reads;public int read()throws IOException{if(++reads>16)throw new IOException("connection interrupted");return 1;}};
        try{storage.store(interrupted,"x.png","image/png",-1);fail();}catch(IOException expected){}
        assertEquals(1,files());assertEquals(1,mapper.rows.size());
    }
    @Test public void databaseExceptionRemovesSavedImage()throws Exception {
        mapper.failInsert=true;try{upload(7L,"x.png",M2ImageFixtures.image("png",0));fail();}catch(IllegalStateException expected){}
        assertEquals(0,files());
    }
    @Test public void zeroRowInsertIsNotSuccessAndRemovesImage()throws Exception {
        mapper.zeroInsert=true;rejected(500,()->upload(7L,"x.png",M2ImageFixtures.image("png",0)));assertEquals(0,files());
    }
    @Test public void outerTransactionRollbackRemovesImage()throws Exception {
        new TransactionTemplate(new MemoryTransactionManager()).execute(status->{
            try{upload(7L,"x.png",M2ImageFixtures.image("png",0));assertEquals(1,files());status.setRollbackOnly();return null;}
            catch(Exception e){throw new RuntimeException(e);}
        });assertEquals(0,files());
    }
    @Test public void outerTransactionCommitRetainsImage()throws Exception {
        new TransactionTemplate(new MemoryTransactionManager()).execute(status->{try{upload(7L,"x.png",M2ImageFixtures.image("png",0));return null;}catch(Exception e){throw new RuntimeException(e);}});
        assertEquals(1,files());
    }
    @Test public void ownersAreIsolatedAndDeletedRowsHidden()throws Exception {
        FileView a=upload(7L,"a.png",M2ImageFixtures.image("png",0));login(8L);upload(8L,"b.png",M2ImageFixtures.image("png",1));login(7L);
        assertEquals(1,service.pageMine(7L,new PageQuery()).getTotal());
        login(8L);rejected(404,()->service.metadataMine(8L,a.getFileId()));rejected(404,()->service.openMine(8L,a.getFileId()));login(7L);
        mapper.rows.get(a.getFileId()).setDeleted(1);assertEquals(0,service.pageMine(7L,new PageQuery()).getTotal());
    }
    @Test public void paginationUsesOwnedCountAndClampsOverflow()throws Exception {
        byte[] b=M2ImageFixtures.image("png",0);for(int i=0;i<21;i++)upload(7L,"x.png",b);
        login(8L);upload(8L,"other.png",b);login(7L);
        PageResult<FileView> first=service.pageMine(7L,new PageQuery(1,10));assertEquals(21,first.getTotal());assertEquals(10,first.getList().size());
        PageResult<FileView> last=service.pageMine(7L,new PageQuery(Integer.MAX_VALUE,10));assertEquals(3,last.getPageNum());assertEquals(1,last.getList().size());
        assertEquals(10,service.pageMine(7L,new PageQuery(1,999)).getPageSize());
        login(99L);assertEquals(1,service.pageMine(99L,new PageQuery(Integer.MAX_VALUE,10)).getPageNum());
    }
    @Test public void storedPathTamperingCannotReadOutsideRoot()throws Exception {
        FileView a=upload(7L,"a.png",M2ImageFixtures.image("png",0));mapper.rows.get(a.getFileId()).setServerPath("../outside.png");
        try{service.openMine(7L,a.getFileId());fail();}catch(IOException expected){}
    }
    @Test public void serviceIndependentlyRequiresMatchingContentType()throws Exception {
        byte[] b=M2ImageFixtures.image("png",1);
        for(String mime:new String[]{"image/jpeg","text/html","application/octet-stream","", "image/jpg"})
            rejected(415,()->service.upload(7L,"a.png",mime,new ByteArrayInputStream(b),b.length));
        rejected(415,()->service.upload(7L,"a.png",null,new ByteArrayInputStream(b),b.length));
        assertEquals(0,files());assertEquals(0,mapper.insertCalls);
    }
    @Test public void serviceAccepts20MiBMinusOneAndExact20MiB()throws Exception {
        IdentifyFileServiceImpl full=new IdentifyFileServiceImpl(mapper,new LocalImageStorage(directory,LocalImageStorage.MAX_IMAGE_BYTES));
        byte[] png=M2ImageFixtures.image("png",1);
        for(int size:new int[]{(int)LocalImageStorage.MAX_IMAGE_BYTES-1,(int)LocalImageStorage.MAX_IMAGE_BYTES}){
            byte[] b=Arrays.copyOf(png,size);
            assertEquals(Long.valueOf(size),full.upload(7L,"boundary.png","image/png",new ByteArrayInputStream(b),size).getFileSize());
        }
        assertEquals(2,files());
    }
    @Test public void serviceRejects20MiBPlusOneWithoutReadingOrWriting()throws Exception {
        IdentifyFileServiceImpl full=new IdentifyFileServiceImpl(mapper,new LocalImageStorage(directory,LocalImageStorage.MAX_IMAGE_BYTES));
        rejected(413,()->full.upload(7L,"x.png","image/png",new InputStream(){public int read(){throw new AssertionError("must reject before reading");}},LocalImageStorage.MAX_IMAGE_BYTES+1));
        assertEquals(0,files());assertEquals(0,mapper.insertCalls);
    }
    @Test public void storageEnforcesActual20MiBLimitEvenForUnknownLength()throws Exception {
        LocalImageStorage full=new LocalImageStorage(directory,LocalImageStorage.MAX_IMAGE_BYTES);
        InputStream oversized=new InputStream(){long remaining=LocalImageStorage.MAX_IMAGE_BYTES+1;
            public int read(){return remaining-- >0?0:-1;}
            public int read(byte[] b,int off,int length){if(remaining==0)return -1;int n=(int)Math.min(remaining,length);Arrays.fill(b,off,off+n,(byte)0);remaining-=n;return n;}
        };
        rejected(413,()->full.store(oversized,"x.png","image/png",-1));assertEquals(0,files());
    }
    static class MemoryTransactionManager extends AbstractPlatformTransactionManager {
        protected Object doGetTransaction(){return new Object();}
        protected void doBegin(Object t,TransactionDefinition d){}
        protected void doCommit(DefaultTransactionStatus s){}
        protected void doRollback(DefaultTransactionStatus s){}
    }
    static class FakeMapper implements IdentifyFileMapper {
        final Map<Long,FileInfo> rows=new LinkedHashMap<>();boolean failInsert,zeroInsert;int insertCalls;
        public int insert(FileInfo f){insertCalls++;if(failInsert)throw new IllegalStateException("database unavailable");if(zeroInsert)return 0;f.setId((long)rows.size()+1);f.setDeleted(0);rows.put(f.getId(),f);return 1;}
        public long countOwned(Long owner){return rows.values().stream().filter(f->owner.equals(f.getUploaderId())&&f.getDeleted()==0).count();}
        public List<FileInfo> pageOwned(Long owner,int offset,int limit){return rows.values().stream().filter(f->owner.equals(f.getUploaderId())&&f.getDeleted()==0).sorted((a,b)->b.getId().compareTo(a.getId())).skip(offset).limit(limit).collect(Collectors.toList());}
        public FileInfo findAny(Long id){return rows.get(id);}
        public FileInfo findOwned(Long id,Long owner){FileInfo f=rows.get(id);return f!=null&&owner.equals(f.getUploaderId())&&f.getDeleted()==0?f:null;}
        public FileInfo lockOwnedFile(Long id,Long owner){throw new UnsupportedOperationException("relation test mapper required");}
        public com.bjfu.senzhi.entity.identify.FileRelation findRelationForUpdate(Long id,String type,Long biz){throw new UnsupportedOperationException("relation test mapper required");}
        public int upsertRelation(com.bjfu.senzhi.entity.identify.FileRelation relation){throw new UnsupportedOperationException("relation test mapper required");}
        public int deleteRelationLogically(Long file,String type,Long biz,Long owner){throw new UnsupportedOperationException("relation test mapper required");}
        public List<FileInfo> listOwnedByBiz(String type,Long biz,Long owner){throw new UnsupportedOperationException("relation test mapper required");}

    }
}
