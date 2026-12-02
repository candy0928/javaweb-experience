package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.identify.FileView;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.service.identify.IdentifyFileService;
import com.bjfu.senzhi.util.CurrentUser;
import org.junit.*;
import org.springframework.web.context.request.RequestContextHolder;
import javax.servlet.http.HttpServletRequest;
import java.io.*;
import static org.junit.Assert.*;

/** 以真实CurrentUser请求上下文测试身份边界，禁止按传入actor自动切换登录人。 */
public class IdentifyFileIdentityTest {
    IdentifyFileServiceTest fixture;IdentifyFileService service;
    @Before public void setup()throws Exception {fixture=new IdentifyFileServiceTest();fixture.setup();service=fixture.service;assertEquals(Long.valueOf(7),CurrentUser.id());}
    @After public void cleanup()throws Exception {fixture.clean();}
    @Test public void cannotUploadAsOtherUserAndDoesNotConsumeStream()throws Exception {
        InputStream unread=new InputStream(){public int read(){throw new AssertionError("must reject before reading");}};
        fixture.rejected(403,()->service.upload(8L,"x.png","image/png",unread,100));
        assertEquals(0,fixture.mapper.insertCalls);assertEquals(0,fixture.files());
    }
    @Test public void cannotListAsOtherUser()throws Exception {fixture.rejected(403,()->service.pageMine(8L,new PageQuery()));}
    @Test public void cannotReadMetadataAsOtherUser()throws Exception {fixture.rejected(403,()->service.metadataMine(8L,1L));}
    @Test public void cannotOpenOriginalAsOtherUser()throws Exception {fixture.rejected(403,()->service.openMine(8L,1L));}
    @Test public void requestContextIsRequiredEvenWithPlausibleActor()throws Exception {
        RequestContextHolder.resetRequestAttributes();
        fixture.rejected(401,()->service.upload(7L,"x.png","image/png",new ByteArrayInputStream(new byte[0]),0));
        fixture.rejected(401,()->service.pageMine(7L,null));fixture.rejected(401,()->service.metadataMine(7L,1L));fixture.rejected(401,()->service.openMine(7L,1L));assertEquals(0,fixture.files());
    }
    @Test public void anonymousRequestCannotSupplyActor()throws Exception {
        IdentifyFileServiceTest.login(null);fixture.rejected(401,()->service.pageMine(7L,null));fixture.rejected(401,()->service.openMine(7L,1L));
    }
    @Test public void legitimateInternalCallUsesCurrentIdentityAndReadsOwnBytes()throws Exception {
        byte[] png=M2ImageFixtures.image("png",1);FileView file=service.upload(CurrentUser.id(),"leaf.png","image/png",new ByteArrayInputStream(png),png.length);
        assertEquals(Long.valueOf(7),fixture.mapper.rows.get(file.getFileId()).getUploaderId());assertEquals(1,service.pageMine(CurrentUser.id(),null).getTotal());assertEquals(file.getFileId(),service.metadataMine(CurrentUser.id(),file.getFileId()).getId());
        try(InputStream in=service.openMine(CurrentUser.id(),file.getFileId())){byte[] actual=new byte[png.length];new DataInputStream(in).readFully(actual);assertArrayEquals(png,actual);}
    }
    @Test public void validSessionFallbackStillWorks()throws Exception {
        HttpServletRequest request=new IdentifyFileControllerTest().request(null,new byte[0],true);SysUser user=new SysUser();user.setId(7L);request.getSession().setAttribute("loginUser",user);IdentifyFileControllerTest.bind(request);
        assertEquals(Long.valueOf(7),CurrentUser.id());assertEquals(0,service.pageMine(7L,null).getTotal());
    }
    @Test public void ownIdentityDoesNotGrantAccessToAnotherOwnersFile()throws Exception {
        IdentifyFileServiceTest.login(8L);FileView other=fixture.upload(8L,"other.png",M2ImageFixtures.image("png",0));
        IdentifyFileServiceTest.login(7L);fixture.rejected(404,()->service.metadataMine(7L,other.getFileId()));fixture.rejected(404,()->service.openMine(7L,other.getFileId()));assertEquals(0,service.pageMine(7L,null).getTotal());
    }
}
