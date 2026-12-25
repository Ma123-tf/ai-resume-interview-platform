package com.ai.resume.payment;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * 模拟支付实现
 */
@Service
public class MockPaymentService implements PaymentService {

    @Override
    public String createPayment(String orderNo, BigDecimal amount, String subject) {
        return "mock://pay?orderNo=" + orderNo + "&amount=" + amount;
    }
}
