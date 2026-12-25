package com.ai.resume.controller;

import com.ai.resume.common.PageResult;
import com.ai.resume.common.Result;
import com.ai.resume.dto.ResumeCreateRequest;
import com.ai.resume.dto.ResumeOptimizeRequest;
import com.ai.resume.entity.ResumeVersion;
import com.ai.resume.security.RequireVip;
import com.ai.resume.security.UserContext;
import com.ai.resume.service.ResumeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resume")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(resumeService.upload(file));
    }

    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody ResumeCreateRequest req) {
        return Result.ok(resumeService.create(UserContext.getUserId(), req));
    }

    /**
     * 流式解析：SSE 推送 start / delta / done / error 事件，首字通常 1 秒内到达
     */
    @PostMapping(value = "/parse/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter parseStream(@Valid @RequestBody ResumeCreateRequest req) {
        return resumeService.createStreaming(UserContext.getUserId(), req);
    }

    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> list(@RequestParam(defaultValue = "1") long pageNum,
                                                        @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(resumeService.list(UserContext.getUserId(), pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(resumeService.detail(UserContext.getUserId(), id));
    }

    @PostMapping("/optimize/{resumeId}")
    public Result<Map<String, Object>> optimize(@PathVariable Long resumeId, @RequestBody(required = false) ResumeOptimizeRequest req) {
        if (req == null) {
            req = new ResumeOptimizeRequest();
        }
        return Result.ok(resumeService.optimize(UserContext.getUserId(), resumeId, req));
    }

    @PostMapping("/{id}/match")
    public Result<Map<String, Object>> match(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        Long jdId = body == null ? null : toLong(body.get("jdId"));
        String jdContent = body == null ? null : (String) body.get("jdContent");
        return Result.ok(resumeService.match(UserContext.getUserId(), id, jdId, jdContent));
    }

    @RequireVip
    @GetMapping("/export/{resumeId}")
    public Result<Map<String, Object>> export(@PathVariable Long resumeId) {
        return Result.ok(resumeService.export(UserContext.getUserId(), resumeId));
    }

    /**
     * 解析失败后的自助恢复：从原始文件重新解析
     */
    @PostMapping("/{id}/reparse")
    public Result<Map<String, Object>> reparse(@PathVariable Long id) {
        return Result.ok(resumeService.reparse(UserContext.getUserId(), id));
    }

    @GetMapping("/{id}/versions")
    public Result<List<ResumeVersion>> versions(@PathVariable Long id) {
        return Result.ok(resumeService.versions(UserContext.getUserId(), id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        resumeService.delete(UserContext.getUserId(), id);
        return Result.ok();
    }

    private Long toLong(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof Number n) {
            return n.longValue();
        }
        return Long.valueOf(o.toString());
    }
}
