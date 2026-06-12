package com.travel.controller;

import com.travel.service.AlipayService;
import com.travel.service.PaymentService;
import com.travel.service.WechatPayService;
import com.wechat.pay.java.service.payments.model.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.io.BufferedReader;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/pay")
public class PayCallbackController {

    private static final Logger log = LoggerFactory.getLogger(PayCallbackController.class);

    @Autowired private PaymentService paymentService;
    @Autowired private AlipayService alipayService;
    @Autowired private WechatPayService wechatPayService;

    @PostMapping("/alipay/notify")
    public String alipayNotify(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Map<String, String[]> requestParams = request.getParameterMap();
        for (Map.Entry<String, String[]> entry : requestParams.entrySet()) {
            String[] values = entry.getValue();
            StringBuilder valueStr = new StringBuilder();
            for (int i = 0; i < values.length; i++) {
                valueStr.append(i == values.length - 1 ? values[i] : values[i] + ",");
            }
            params.put(entry.getKey(), valueStr.toString());
        }

        log.info("Received Alipay notify, out_trade_no={}", params.get("out_trade_no"));

        boolean verified = alipayService.verifyNotify(params);
        if (!verified) {
            log.warn("Alipay notify signature verification failed");
            return "failure";
        }

        String tradeStatus = params.get("trade_status");
        String paymentNo = params.get("out_trade_no");
        String tradeNo = params.get("trade_no");

        if ("TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus)) {
            paymentService.handleCallback(paymentNo, tradeNo, true, params.toString());
        } else if ("TRADE_CLOSED".equals(tradeStatus)) {
            paymentService.handleCallback(paymentNo, tradeNo, false, params.toString());
        }

        return "success";
    }

    @PostMapping("/wechat/notify")
    public Map<String, String> wechatNotify(HttpServletRequest request) {
        Map<String, String> result = new HashMap<>();
        try {
            String body;
            try (BufferedReader reader = request.getReader()) {
                body = reader.lines().collect(Collectors.joining());
            }

            String serialNumber = request.getHeader("Wechatpay-Serial");
            String nonce = request.getHeader("Wechatpay-Nonce");
            String timestamp = request.getHeader("Wechatpay-Timestamp");
            String signature = request.getHeader("Wechatpay-Signature");

            log.info("Received WeChat notify, serial={}", serialNumber);

            Transaction transaction = wechatPayService.parseNotification(body, serialNumber, nonce, timestamp, signature);
            if (transaction == null) {
                log.warn("WeChat notify parse failed");
                result.put("code", "FAIL");
                result.put("message", "签名验证失败");
                return result;
            }

            String paymentNo = transaction.getOutTradeNo();
            String tradeNo = transaction.getTransactionId();
            Transaction.TradeStateEnum state = transaction.getTradeState();

            if (state == Transaction.TradeStateEnum.SUCCESS) {
                paymentService.handleCallback(paymentNo, tradeNo, true, body);
            } else if (state == Transaction.TradeStateEnum.CLOSED || state == Transaction.TradeStateEnum.PAYERROR) {
                paymentService.handleCallback(paymentNo, tradeNo, false, body);
            }

            result.put("code", "SUCCESS");
            result.put("message", "成功");
        } catch (Exception e) {
            log.error("WeChat notify processing error: {}", e.getMessage());
            result.put("code", "FAIL");
            result.put("message", "处理失败");
        }
        return result;
    }
}
