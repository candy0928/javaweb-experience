package com.bjfu.senzhi.audio;

import com.bjfu.senzhi.controller.identify.IdentifyFileController;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.identify.FileView;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.service.identify.IdentifyFileService;
import com.bjfu.senzhi.service.identify.IdentifySearchService;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import org.junit.Test;
import org.springframework.ui.ExtendedModelMap;
import static org.junit.Assert.*;

public class AudioFileFilterTest {
    private static class Search extends IdentifySearchService {
        String media, format;
        @Override public PageResult<FileView> files(PageQuery q, String keyword, String media, String format) {
            this.media=media; this.format=format;
            return PageResult.of(0,q,Collections.<FileView>emptyList());
        }
    }
    private Search page(String module, String media, String format) throws Exception {
        IdentifyFileService files=(IdentifyFileService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{IdentifyFileService.class},(p,m,a)->20L*1024*1024);
        IdentifyFileController controller=new IdentifyFileController(files);
        Search search=new Search(); Field field=IdentifyFileController.class.getDeclaredField("search");field.setAccessible(true);field.set(controller,search);
        Map<String,Object> values=new HashMap<>();
        HttpSession session=(HttpSession)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{HttpSession.class},(p,m,a)->{
            if(m.getName().equals("getAttribute"))return values.get(a[0]);
            if(m.getName().equals("setAttribute"))values.put((String)a[0],a[1]);return null;
        });
        SysUser user=new SysUser();user.setId(7L);
        HttpServletRequest request=(HttpServletRequest)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{HttpServletRequest.class},(p,m,a)->{
            if(m.getName().equals("getAttribute"))return "loginUser".equals(a[0])?user:null;
            if(m.getName().equals("getSession"))return session;
            if(m.getName().equals("getParameter"))return "module".equals(a[0])?module:null;
            return null;
        });
        ExtendedModelMap model=new ExtendedModelMap();
        assertEquals("identify/file_list",controller.page(1,10,null,media,format,request,model));
        assertEquals(search.media,model.get("mediaType"));
        return search;
    }
    @Test public void audioModeCannotBeChangedToImageByQueryParameter()throws Exception {Search s=page("audio","IMAGE",null);assertEquals("AUDIO",s.media);}
    @Test public void resetKeepsAudioScopeAndConflictingImageFormatIsCleared()throws Exception {Search s=page("audio",null,"image/png");assertEquals("AUDIO",s.media);assertNull(s.format);}
    @Test public void normalImageListKeepsItsOriginalFilters()throws Exception {Search s=page(null,"IMAGE","image/png");assertEquals("IMAGE",s.media);assertEquals("image/png",s.format);}
}
