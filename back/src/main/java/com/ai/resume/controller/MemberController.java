package com.ai.resume.controller;

import com.ai.resume.common.PageResult;
import com.ai.resume.common.Result;
import com.ai.resume.dto.OrderCreateRequest;
import com.ai.resume.entity.MemberOrder;
import com.ai.resume.entity.MemberPlan;
import com.ai.resume.security.UserContext;
import com.ai.resume.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/member")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @GetMapping("/plan/list")
    public Result<List<MemberPlan>> plans() {
        return Result.ok(memberService.plans());
    }

    @PostMapping("/order/create")
    public Result<Map<String, Object>> createOrder(@Valid @RequestBody OrderCreateRequest req) {
        return Result.ok(memberService.createOrder(UserContext.getUserId(), req.getPlanId()));
    }

    @PostMapping("/order/mock-pay/{orderNo}")
    public Result<Void> mockPay(@PathVariable String orderNo) {
        memberService.mockPay(UserContext.getUserId(), orderNo);
        return Result.ok();
    }

    @PostMapping("/order/callback")
    public Result<Map<String, String>> callback(@RequestBody(required = false) Map<String, Object> body) {
        String orderNo = body == null ? null : String.valueOf(body.getOrDefault("orderNo", ""));
        memberService.paySuccess(orderNo);
        Map<String, String> resp = new java.util.HashMap<>();
        resp.put("code", "SUCCESS");
        return Result.ok(resp);
    }

    @GetMapping("/order/list")
    public Result<PageResult<MemberOrder>> orderList(@RequestParam(defaultValue = "1") long pageNum,
                                                     @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(memberService.orderList(UserContext.getUserId(), pageNum, pageSize));
    }
}
