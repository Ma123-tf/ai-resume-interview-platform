package com.ai.resume.controller;

import com.ai.resume.common.Result;
import com.ai.resume.dto.AssistAnswerRequest;
import com.ai.resume.security.UserContext;
import com.ai.resume.service.AssistService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/assist")
@RequiredArgsConstructor
public class AssistController {

    private final AssistService assistService;

    @GetMapping("/asr-config")
    public Result<Map<String, Object>> asrConfig() {
        return Result.ok(assistService.asrConfig());
    }

    @PostMapping("/answer")
    public Result<Map<String, Object>> answer(@Valid @RequestBody AssistAnswerRequest req) {
        return Result.ok(assistService.answer(UserContext.getUserId(), req));
    }
}
