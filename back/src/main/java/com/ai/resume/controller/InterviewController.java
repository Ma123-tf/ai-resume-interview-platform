package com.ai.resume.controller;

import com.ai.resume.common.PageResult;
import com.ai.resume.common.Result;
import com.ai.resume.dto.ChatRequest;
import com.ai.resume.dto.InterviewCreateRequest;
import com.ai.resume.entity.InterviewSession;
import com.ai.resume.security.UserContext;
import com.ai.resume.service.InterviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/interview")
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewService interviewService;

    @PostMapping("/session")
    public Result<Map<String, Object>> create(@Valid @RequestBody InterviewCreateRequest req) {
        return Result.ok(interviewService.createSession(UserContext.getUserId(), req));
    }

    @PostMapping("/session/{sessionId}/chat")
    public Result<Map<String, Object>> chat(@PathVariable Long sessionId, @Valid @RequestBody ChatRequest req) {
        return Result.ok(interviewService.chat(UserContext.getUserId(), sessionId, req));
    }

    @PostMapping("/session/{sessionId}/finish")
    public Result<Map<String, Object>> finish(@PathVariable Long sessionId) {
        return Result.ok(interviewService.finish(UserContext.getUserId(), sessionId));
    }

    @GetMapping("/list")
    public Result<PageResult<InterviewSession>> list(@RequestParam(defaultValue = "1") long pageNum,
                                                     @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(interviewService.list(UserContext.getUserId(), pageNum, pageSize));
    }

    @GetMapping("/session/{sessionId}")
    public Result<Map<String, Object>> detail(@PathVariable Long sessionId) {
        return Result.ok(interviewService.detail(UserContext.getUserId(), sessionId));
    }

    @DeleteMapping("/session/{sessionId}")
    public Result<Void> delete(@PathVariable Long sessionId) {
        interviewService.delete(UserContext.getUserId(), sessionId);
        return Result.ok();
    }
}
