package com.ai.resume.controller;

import com.ai.resume.common.Result;
import com.ai.resume.entity.Banner;
import com.ai.resume.entity.Notice;
import com.ai.resume.service.BannerService;
import com.ai.resume.service.NoticeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ContentController {

    private final NoticeService noticeService;
    private final BannerService bannerService;

    @GetMapping("/notice/list")
    public Result<List<Notice>> notices(@RequestParam(required = false) String type) {
        return Result.ok(noticeService.list(type));
    }

    @GetMapping("/banner/list")
    public Result<List<Banner>> banners() {
        return Result.ok(bannerService.list());
    }
}
