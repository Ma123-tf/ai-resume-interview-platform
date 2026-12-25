package com.ai.resume.controller;

import com.ai.resume.common.Result;
import com.ai.resume.entity.ResumeTemplate;
import com.ai.resume.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/template")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    @GetMapping("/list")
    public Result<List<ResumeTemplate>> list() {
        return Result.ok(templateService.list());
    }
}
