package com.bjfu.senzhi.identify;

import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.identify.GalleryMapper;
import com.bjfu.senzhi.service.identify.*;
import org.junit.*;
import java.util.*;
import static org.junit.Assert.*;

public class GalleryServiceTest {
    private final IdentifyFileServiceTest.FakeMapper files = new IdentifyFileServiceTest.FakeMapper();
    private List<Long> deleted;
    private String name;
    private final GalleryService service = new GalleryService(new GalleryMapper() {
        public List<String> communityTables() {return Arrays.asList("post_image","post_revision");}
        public List<Long> usedImages(List<Long> ids, boolean posts, boolean revisions) {
            assertTrue(posts && revisions);
            return ids.contains(2L) ? Collections.singletonList(2L) : Collections.emptyList();
        }
        public int rename(Long owner,Long id,String value) { name=value; return 1; }
        public int remove(Long owner,List<Long> ids) { deleted=ids; return ids.size(); }
    }, files, new LocalImageStorage());

    @Test public void sqlHandlesBothCommunitySchemas() throws Exception {
        org.apache.ibatis.session.Configuration config = new org.apache.ibatis.session.Configuration();
        String path = "mybatis/mapper/GalleryMapper.xml";
        try (java.io.InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
            new org.apache.ibatis.builder.xml.XMLMapperBuilder(in,config,path,config.getSqlFragments()).parse();
        }
        Map<String,Object> args = new HashMap<>();
        args.put("ids", Arrays.asList(1L,2L));
        String ns = GalleryMapper.class.getName() + ".";
        for (boolean installed : new boolean[]{false,true}) {
            args.put("posts",installed);
            args.put("revisions",installed);
            String sql = config.getMappedStatement(ns+"usedImages").getBoundSql(args).getSql();
            assertEquals(installed,sql.contains("post_image"));
            assertEquals(installed,sql.contains("post_revision"));
            for (String table : Arrays.asList("identify_task","file_relation","species_sample","expert_profile"))
                assertTrue(sql.contains(table));
        }
        for (String method : Arrays.asList("rename","remove")) {
            String sql = config.getMappedStatement(ns+method).getBoundSql(args).getSql();
            assertTrue(sql.contains("uploader_id=?") && sql.contains("deleted=0") && sql.contains("media_type='IMAGE'"));
        }
    }

    @Before public void prepare() {
        for(int i=1;i<=3;i++) {
            FileInfo f=new FileInfo();
            f.setOriginalName("leaf.png"); f.setFileType("image/png"); f.setMediaType(i==3?"AUDIO":"IMAGE");
            f.setUploaderId(7L); f.setDeleted(0); files.insert(f);
        }
    }
    private void reject(int code,Runnable action) {
        try {action.run();fail("expected rejection");}
        catch (BizException e) {assertEquals(code,e.getCode());}
        assertNull(deleted); assertNull(name);
    }
    @Test public void renameKeepsSuffix() {service.rename(7L,1L," 银杏 ");assertEquals("银杏.png",name);}
    @Test public void rejectPath() {reject(422,()->service.rename(7L,1L,"../other"));}
    @Test public void rejectOtherOwner() {reject(404,()->service.remove(8L,Arrays.asList(1L)));}
    @Test public void rejectAudio() {reject(404,()->service.remove(7L,Arrays.asList(3L)));}
    @Test public void rejectWholeBatch() {reject(409,()->service.remove(7L,Arrays.asList(1L,2L)));}
    @Test public void deduplicate() {assertEquals(1,service.remove(7L,Arrays.asList(1L,1L)));assertEquals(Arrays.asList(1L),deleted);}
}
