package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 骨架的「一条竖切」：页面 → Controller → Service → Mapper → MySQL → JSP。
 *
 * <p>验收标准：/hello 页面上的账号名必须来自数据库。
 * 改库里的 real_name 再刷新页面，页面内容应随之变化 —— 若写死字符串，
 * 说明数据没走库，骨架不算通过。</p>
 */
@Controller
public class HelloController {

    private static final Logger log = LoggerFactory.getLogger(HelloController.class);

    @Autowired
    private UserService userService;

    /** 根路径重定向到自检页（DispatcherServlet 映射 "/"，welcome-file 不再生效） */
    @RequestMapping(value = "/", method = RequestMethod.GET)
    public String index() {
        return "redirect:/hello";
    }

    @RequestMapping(value = "/hello", method = RequestMethod.GET)
    public String hello(Model model, HttpServletRequest request) {        SysUser dbUser = userService.getById(1L);

        model.addAttribute("dbUserName", dbUser == null ? "（库中没有 id=1 的用户）" : dbUser.getRealName());
        model.addAttribute("dbUserAccount", dbUser == null ? "-" : dbUser.getAccount());
        model.addAttribute("userCount", userService.countAll());
        model.addAttribute("dbTime", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));

        ServletContext ctx = request.getServletContext();
        model.addAttribute("serverInfo", ctx.getServerInfo());
        model.addAttribute("javaVersion", System.getProperty("java.version"));
        model.addAttribute("contextPath", request.getContextPath());
        return "hello";
    }

    /**
     * 健康检查（纯文本）：部署后第一件事就是访问它，
     * 能区分「应用没起来」和「应用起来了但库连不上」。
     */
    @RequestMapping(value = "/health", method = RequestMethod.GET)
    public void health(HttpServletResponse response) throws Exception {
        response.setContentType("text/plain;charset=UTF-8");
        PrintWriter out = response.getWriter();
        try {
            int count = userService.countAll();
            out.println("OK");
            out.println("users=" + count);
        } catch (Exception e) {
            log.error("健康检查失败：数据库不可用", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.println("DB_ERROR: " + e.getMessage());
        }
        out.flush();
    }
}
