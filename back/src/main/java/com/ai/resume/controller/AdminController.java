package com.ai.resume.controller;

import com.ai.resume.common.PageResult;
import com.ai.resume.common.Result;
import com.ai.resume.entity.*;
import com.ai.resume.security.RequireAdmin;
import com.ai.resume.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@RequireAdmin
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(adminService.dashboard());
    }

    @GetMapping("/user/list")
    public Result<PageResult<User>> userList(@RequestParam(defaultValue = "1") long pageNum,
                                             @RequestParam(defaultValue = "10") long pageSize,
                                             @RequestParam(required = false) String keyword) {
        return Result.ok(adminService.userPage(pageNum, pageSize, keyword));
    }

    @PutMapping("/user/{id}/status")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Integer status = body.get("status") == null ? 1 : Integer.valueOf(body.get("status").toString());
        adminService.updateUserStatus(id, status);
        return Result.ok();
    }

    /**
     * 订单列表：keyword 支持订单号/用户名/昵称，payStatus 1已支付 0待支付，日期格式 yyyy-MM-dd
     */
    @GetMapping("/order/list")
    public Result<Map<String, Object>> orderList(@RequestParam(defaultValue = "1") long pageNum,
                                                 @RequestParam(defaultValue = "10") long pageSize,
                                                 @RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) Integer payStatus,
                                                 @RequestParam(required = false) String startDate,
                                                 @RequestParam(required = false) String endDate) {
        return Result.ok(adminService.orderPage(pageNum, pageSize, keyword, payStatus, startDate, endDate));
    }

    @GetMapping("/question/list")
    public Result<PageResult<QuestionBank>> questionList(@RequestParam(defaultValue = "1") long pageNum,
                                                         @RequestParam(defaultValue = "10") long pageSize,
                                                         @RequestParam(required = false) String keyword) {
        return Result.ok(adminService.questionPage(pageNum, pageSize, keyword));
    }

    @PostMapping("/question")
    public Result<Void> saveQuestion(@RequestBody QuestionBank question) {
        adminService.saveQuestion(question);
        return Result.ok();
    }

    @DeleteMapping("/question/{id}")
    public Result<Void> deleteQuestion(@PathVariable Long id) {
        adminService.deleteQuestion(id);
        return Result.ok();
    }

    @GetMapping("/jd/list")
    public Result<PageResult<JdInfo>> jdList(@RequestParam(defaultValue = "1") long pageNum,
                                             @RequestParam(defaultValue = "10") long pageSize,
                                             @RequestParam(required = false) String keyword) {
        return Result.ok(adminService.jdPage(pageNum, pageSize, keyword));
    }

    @PostMapping("/jd")
    public Result<Void> saveJd(@RequestBody JdInfo jd) {
        adminService.saveJd(jd);
        return Result.ok();
    }

    @DeleteMapping("/jd/{id}")
    public Result<Void> deleteJd(@PathVariable Long id) {
        adminService.deleteJd(id);
        return Result.ok();
    }

    @GetMapping("/notice/list")
    public Result<PageResult<Notice>> noticeList(@RequestParam(defaultValue = "1") long pageNum,
                                                 @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(adminService.noticePage(pageNum, pageSize));
    }

    @PostMapping("/notice")
    public Result<Void> saveNotice(@RequestBody Notice notice) {
        adminService.saveNotice(notice);
        return Result.ok();
    }

    @DeleteMapping("/notice/{id}")
    public Result<Void> deleteNotice(@PathVariable Long id) {
        adminService.deleteNotice(id);
        return Result.ok();
    }

    @GetMapping("/banner/list")
    public Result<PageResult<Banner>> bannerList(@RequestParam(defaultValue = "1") long pageNum,
                                                 @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(adminService.bannerPage(pageNum, pageSize));
    }

    @PostMapping("/banner")
    public Result<Void> saveBanner(@RequestBody Banner banner) {
        adminService.saveBanner(banner);
        return Result.ok();
    }

    @DeleteMapping("/banner/{id}")
    public Result<Void> deleteBanner(@PathVariable Long id) {
        adminService.deleteBanner(id);
        return Result.ok();
    }

    @GetMapping("/feedback/list")
    public Result<PageResult<UserFeedback>> feedbackList(@RequestParam(defaultValue = "1") long pageNum,
                                                         @RequestParam(defaultValue = "10") long pageSize,
                                                         @RequestParam(required = false) Integer status) {
        return Result.ok(adminService.feedbackPage(pageNum, pageSize, status));
    }

    @PutMapping("/feedback/{id}/reply")
    public Result<Void> replyFeedback(@PathVariable Long id, @RequestBody Map<String, String> body) {
        adminService.replyFeedback(id, body.get("reply"));
        return Result.ok();
    }

    @GetMapping("/log/list")
    public Result<PageResult<OperateLog>> logList(@RequestParam(defaultValue = "1") long pageNum,
                                                  @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(adminService.logPage(pageNum, pageSize));
    }
}
