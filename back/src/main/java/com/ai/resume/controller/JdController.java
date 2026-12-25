package com.ai.resume.controller;

import com.ai.resume.common.PageResult;
import com.ai.resume.common.Result;
import com.ai.resume.entity.JdInfo;
import com.ai.resume.service.JdService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/jd")
@RequiredArgsConstructor
public class JdController {

    private final JdService jdService;

    @GetMapping("/list")
    public Result<PageResult<JdInfo>> list(@RequestParam(required = false) String industry,
                                           @RequestParam(required = false) String jobCategory,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(defaultValue = "1") long pageNum,
                                           @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(jdService.list(industry, jobCategory, keyword, pageNum, pageSize));
    }

    @GetMapping("/hot")
    public Result<List<JdInfo>> hot(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(jdService.hot(limit));
    }

    @GetMapping("/{id}")
    public Result<JdInfo> detail(@PathVariable Long id) {
        return Result.ok(jdService.detail(id));
    }
}
