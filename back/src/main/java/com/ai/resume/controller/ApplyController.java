package com.ai.resume.controller;

import com.ai.resume.common.PageResult;
import com.ai.resume.common.Result;
import com.ai.resume.dto.ApplyRequest;
import com.ai.resume.security.UserContext;
import com.ai.resume.service.ApplyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/apply")
@RequiredArgsConstructor
public class ApplyController {

    private final ApplyService applyService;

    @PostMapping
    public Result<Void> apply(@Valid @RequestBody ApplyRequest req) {
        applyService.apply(UserContext.getUserId(), req);
        return Result.ok();
    }

    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> list(@RequestParam(defaultValue = "1") long pageNum,
                                                        @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(applyService.list(UserContext.getUserId(), pageNum, pageSize));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        applyService.delete(UserContext.getUserId(), id);
        return Result.ok();
    }
}
