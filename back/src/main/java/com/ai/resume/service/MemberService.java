package com.ai.resume.service;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.common.PageResult;
import com.ai.resume.config.PlatformProperties;
import com.ai.resume.entity.MemberOrder;
import com.ai.resume.entity.MemberPlan;
import com.ai.resume.entity.PaymentRecord;
import com.ai.resume.entity.User;
import com.ai.resume.mapper.MemberOrderMapper;
import com.ai.resume.mapper.MemberPlanMapper;
import com.ai.resume.mapper.PaymentRecordMapper;
import com.ai.resume.mapper.UserMapper;
import com.ai.resume.payment.PaymentService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberPlanMapper planMapper;
    private final MemberOrderMapper orderMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final UserMapper userMapper;
    private final PaymentService paymentService;
    private final PlatformProperties props;

    public List<MemberPlan> plans() {
        return planMapper.selectList(new LambdaQueryWrapper<MemberPlan>()
                .eq(MemberPlan::getEnableFlag, 1).orderByAsc(MemberPlan::getSort));
    }

    @Transactional
    public Map<String, Object> createOrder(Long userId, Long planId) {
        MemberPlan plan = planMapper.selectById(planId);
        if (plan == null || plan.getEnableFlag() == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "套餐不存在或已下架");
        }
        String orderNo = generateOrderNo();
        MemberOrder order = new MemberOrder();
        order.setUserId(userId);
        order.setOrderNo(orderNo);
        order.setPlanId(planId);
        order.setPlanName(plan.getPlanName());
        order.setMemberMonth(plan.getPlanMonth());
        order.setPayAmount(plan.getPrice());
        order.setDiscountAmount(java.math.BigDecimal.ZERO);
        order.setPayStatus(0);
        orderMapper.insert(order);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderNo", orderNo);
        result.put("payAmount", plan.getPrice());
        result.put("payStatus", 0);

        if ("mock".equals(props.getPayment().getMode()) && props.getPayment().isMockAutoSuccess()) {
            paySuccess(orderNo);
            result.put("payStatus", 1);
            result.put("payUrl", null);
        } else {
            String payUrl = paymentService.createPayment(orderNo, plan.getPrice(), plan.getPlanName());
            result.put("payUrl", payUrl);
        }
        return result;
    }

    @Transactional
    public void mockPay(Long userId, String orderNo) {
        MemberOrder order = orderMapper.selectOne(new LambdaQueryWrapper<MemberOrder>()
                .eq(MemberOrder::getOrderNo, orderNo));
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        paySuccess(orderNo);
    }

    /**
     * 支付成功处理（模拟支付与真实回调共用）
     */
    @Transactional
    public void paySuccess(String orderNo) {
        MemberOrder order = orderMapper.selectOne(new LambdaQueryWrapper<MemberOrder>()
                .eq(MemberOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        if (order.getPayStatus() == 1) {
            return;
        }
        MemberPlan plan = planMapper.selectById(order.getPlanId());
        if (plan == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "套餐不存在");
        }

        // 更新订单
        order.setPayStatus(1);
        order.setPayType("mock");
        order.setPayTime(LocalDateTime.now());
        order.setChannelOrderNo("MOCK" + System.currentTimeMillis());
        orderMapper.updateById(order);

        // 开通/续费会员
        User user = userMapper.selectById(order.getUserId());
        LocalDateTime base = user.getMemberExpireTime() != null && user.getMemberExpireTime().isAfter(LocalDateTime.now())
                ? user.getMemberExpireTime() : LocalDateTime.now();
        LocalDateTime newExpire = base.plusMonths(plan.getPlanMonth());
        user.setMemberStatus(1);
        user.setMemberPlanId(plan.getId());
        user.setMemberExpireTime(newExpire);
        userMapper.updateById(user);

        order.setMemberExpireTime(newExpire);
        orderMapper.updateById(order);

        // 支付流水
        PaymentRecord record = new PaymentRecord();
        record.setPaymentNo("PAY" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(1000, 9999));
        record.setOrderNo(orderNo);
        record.setUserId(order.getUserId());
        record.setPayType("mock");
        record.setPayAmount(order.getPayAmount());
        record.setPayStatus(1);
        record.setChannelOrderNo(order.getChannelOrderNo());
        record.setPayTime(LocalDateTime.now());
        paymentRecordMapper.insert(record);
    }

    public PageResult<MemberOrder> orderList(Long userId, long pageNum, long pageSize) {
        Page<MemberOrder> page = orderMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<MemberOrder>().eq(MemberOrder::getUserId, userId)
                        .orderByDesc(MemberOrder::getCreateTime));
        return PageResult.of(page);
    }

    private String generateOrderNo() {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "MO" + ts + ThreadLocalRandom.current().nextInt(1000, 9999);
    }
}
