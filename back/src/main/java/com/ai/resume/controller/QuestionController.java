package com.ai.resume.controller;

import com.ai.resume.common.PageResult;
import com.ai.resume.common.Result;
import com.ai.resume.entity.QuestionBank;
import com.ai.resume.service.QuestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/question")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    @GetMapping("/category")
    public Result<List<Map<String, Object>>> category() {
        return Result.ok(questionService.category());
    }

    @GetMapping("/list")
    public Result<PageResult<QuestionBank>> list(@RequestParam(required = false) String industry,
                                                 @RequestParam(required = false) String jobTitle,
                                                 @RequestParam(required = false) Integer difficulty,
                                                 @RequestParam(required = false) String questionType,
                                                 @RequestParam(defaultValue = "1") long pageNum,
                                                 @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(questionService.list(industry, jobTitle, difficulty, questionType, pageNum, pageSize));
    }

    @GetMapping("/hot")
    public Result<List<QuestionBank>> hot(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(questionService.hot(limit));
    }

    @GetMapping("/{id}")
    public Result<QuestionBank> detail(@PathVariable Long id) {
        return Result.ok(questionService.detail(id));
    }
}
