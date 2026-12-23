package com.bjfu.senzhi.controller.audio;

import com.bjfu.senzhi.controller.identify.IdentifyFileController;
import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.audio.AudioListService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@RestController
@RequestMapping("/api/audio")
public class AudioListController {
    private final AudioListService lists;

    public AudioListController(AudioListService lists) {
        this.lists = lists;
    }

    @PostMapping("/tasks/batchDelete")
    public Result<DeleteResult> removeTasks(@RequestParam(value = "ids[]", required = false) List<Long> ids,
                                          HttpServletRequest request) {
        verifyCsrf(request);
        return Result.ok(lists.removeTasks(ids));
    }

    @PostMapping("/files/batchDelete")
    public Result<DeleteResult> removeFiles(@RequestParam(value = "ids[]", required = false) List<Long> ids,
                                          HttpServletRequest request) {
        verifyCsrf(request);
        return Result.ok(lists.removeFiles(ids));
    }

    private void verifyCsrf(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object expected = session == null ? null : session.getAttribute(IdentifyFileController.SESSION_CSRF);
        String supplied = request.getHeader("X-CSRF-Token");
        if (!(expected instanceof String) || supplied == null || !MessageDigest.isEqual(
                ((String) expected).getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8))) {
            throw new BizException(403, "页面已过期，请刷新后重试");
        }
    }

    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<Object>> business(BizException error) {
        return ResponseEntity.status(error.getCode()).body(Result.fail(error.getCode(), error.getMessage()));
    }
}
