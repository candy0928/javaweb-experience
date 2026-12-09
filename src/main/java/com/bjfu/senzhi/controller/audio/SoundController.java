package com.bjfu.senzhi.controller.audio;

import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.audio.SoundRecognitionService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

@Controller
@RequestMapping("/audio/task")
public class SoundController {
    private static final String CSRF = "m3SoundCsrf";
    private static final String NONCES = "m3SoundSubmissions";
    private final SoundRecognitionService sound;
    @Autowired public SoundController(SoundRecognitionService sound) { this.sound = sound; }
    @GetMapping("/new")
    public String newTask(@RequestParam(value = "fileId", required = false) Long fileId,
                          HttpServletRequest request, Model model) {
        // 游客可以"看"知音页（上传与创建仍要求登录）
        boolean guest = com.bjfu.senzhi.util.CurrentUser.get() == null;
        if (!guest) {
            try { sound.requireActor(); }
            catch (BizException denied) {
                if (denied.getCode() == 401 || denied.getCode() == 403) guest = true; else throw denied;
            }
        }
        model.addAttribute("guestMode", guest);
        if (guest) {
            model.addAttribute("workbenchPermissions", java.util.Collections.singletonMap("IDENTIFY", Boolean.FALSE));
            return "audio/task_new";
        }
        if (fileId != null) model.addAttribute("uploadedFile", sound.audioFile(fileId));
        HttpSession session = request.getSession();
        synchronized (session) {
            if (session.getAttribute(CSRF) == null) session.setAttribute(CSRF, UUID.randomUUID().toString());
            Set<String> nonces = nonces(session);
            while (nonces.size() >= 8) { Iterator<String> first = nonces.iterator(); first.next(); first.remove(); }
            String nonce = UUID.randomUUID().toString(); nonces.add(nonce);
            model.addAttribute("audioCsrf", session.getAttribute(CSRF)); model.addAttribute("submissionToken", nonce);
        }
        return "audio/task_new";
    }
    @PostMapping
    public String create(@RequestParam(value = "fileId", required = false) Long fileId,
                         @RequestParam(value = "csrfToken", required = false) String token,
                         @RequestParam(value = "submissionToken", required = false) String nonce,
                         HttpServletRequest request) {
        sound.requireActor();
        HttpSession session = request.getSession(false);
        if (session == null) throw new BizException(401, "请重新登录");
        synchronized (session) {
            Object expected = session.getAttribute(CSRF);
            if (!(expected instanceof String) || token == null || !MessageDigest.isEqual(((String) expected).getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8)))
                throw new BizException(403, "页面已失效，请刷新后重新提交");
            if (nonce == null || !nonces(session).remove(nonce)) throw new BizException(409, "请勿重复提交，请刷新任务页面");
        }
        return "redirect:/audio/task/" + sound.createAndRecognize(fileId);
    }
    @GetMapping("/{id}")
    public String result(@PathVariable("id") Long id, Model model) {
        com.bjfu.senzhi.dto.audio.SoundTaskView task = sound.detail(id);
        model.addAttribute("sound", task);
        model.addAttribute("canSaveSoundObservation", sound.canSaveObservation(task));
        model.addAttribute("canAskSoundExpert", sound.canAskExpert(task));
        return "audio/task_result";
    }
    @ExceptionHandler(BizException.class)
    public ModelAndView failure(BizException failure) {
        ModelAndView view = new ModelAndView("error");
        view.setStatus(HttpStatus.valueOf(failure.getCode()));
        view.addObject("code", failure.getCode()); view.addObject("message", failure.getMessage()); return view;
    }
    @SuppressWarnings("unchecked")
    private Set<String> nonces(HttpSession session) {
        Object value = session.getAttribute(NONCES);
        if (!(value instanceof Set)) { value = new LinkedHashSet<String>(); session.setAttribute(NONCES, value); }
        return (Set<String>) value;
    }
}
