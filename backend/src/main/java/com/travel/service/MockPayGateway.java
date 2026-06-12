package com.travel.service;

import cn.hutool.core.util.IdUtil;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class MockPayGateway {

    public Map<String, String> createOrder(String paymentNo, BigDecimal amount, String subject, String payMethod) {
        Map<String, String> result = new HashMap<>();
        result.put("paymentNo", paymentNo);
        result.put("payUrl", "/mock-pay/cashier?paymentNo=" + paymentNo);
        if ("ALIPAY".equals(payMethod)) {
            result.put("gateway", "ALIPAY_SANDBOX");
            result.put("qrCode", "https://qr.alipay.com/mock_" + paymentNo);
        } else {
            result.put("gateway", "WECHAT_SANDBOX");
            result.put("qrCode", "weixin://wxpay/bizpayurl?mock_" + paymentNo);
        }
        return result;
    }

    public Map<String, Object> generateCallback(String paymentNo, boolean success) {
        Map<String, Object> callback = new HashMap<>();
        callback.put("payment_no", paymentNo);
        callback.put("trade_no", "MOCK_" + IdUtil.getSnowflakeNextIdStr());
        callback.put("trade_status", success ? "TRADE_SUCCESS" : "TRADE_CLOSED");
        callback.put("timestamp", LocalDateTime.now().toString());
        callback.put("sign", "mock_sign_" + System.currentTimeMillis());
        return callback;
    }

    public Map<String, Object> refund(String paymentNo, BigDecimal amount) {
        Map<String, Object> result = new HashMap<>();
        result.put("refund_trade_no", "REFUND_MOCK_" + IdUtil.getSnowflakeNextIdStr());
        result.put("status", "SUCCESS");
        result.put("amount", amount);
        return result;
    }
}
