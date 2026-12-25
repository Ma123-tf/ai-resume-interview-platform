package com.ai.resume.controller;

import com.ai.resume.common.PageResult;
import com.ai.resume.common.Result;
import com.ai.resume.dto.FeedbackRequest;
import com.ai.resume.entity.UserFeedback;
import com.ai.resume.security.UserContext;
import com.ai.resume.service.FeedbackService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;

    @PostMapping
    public Result<Void> create(@Valid @RequestBody FeedbackRequest req) {
        feedbackService.create(UserContext.getUserId(), req);
        return Result.ok();
    }

    @GetMapping("/my")
    public Result<PageResult<UserFeedback>> my(@RequestParam(defaultValue = "1") long pageNum,
                                               @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(feedbackService.myList(UserContext.getUserId(), pageNum, pageSize));
    }
}
