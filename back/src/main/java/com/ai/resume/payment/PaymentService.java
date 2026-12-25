package com.ai.resume.payment;

import java.math.BigDecimal;

/**
 * 支付服务抽象（当前为模拟支付，后续可扩展微信/支付宝）
 */
public interface PaymentService {

    /**
     * 创建支付，返回支付链接/凭证
     */
    String createPayment(String orderNo, BigDecimal amount, String subject);
}
