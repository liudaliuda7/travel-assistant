package com.travel.controller;

import com.travel.common.BusinessException;
import com.travel.common.ErrorCode;
import com.travel.common.Result;
import com.travel.entity.PaymentRecord;
import com.travel.service.MockPayGateway;
import com.travel.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/mock-pay")
public class MockPayController {

    @Autowired private PaymentService paymentService;
    @Autowired private MockPayGateway mockPayGateway;

    @GetMapping("/cashier")
    public Result<Map<String, Object>> cashier(@RequestParam String paymentNo) {
        PaymentRecord record = paymentService.getPaymentByNo(paymentNo);
        if (record == null) {
            throw new BusinessException(ErrorCode.PAY_001, "支付记录不存在");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("paymentNo", record.getPaymentNo());
        data.put("orderNo", record.getOrderNo());
        data.put("orderType", record.getOrderType());
        data.put("amount", record.getAmount());
        data.put("payMethod", record.getPayMethod());
        data.put("status", record.getStatus());
        data.put("expireTime", record.getExpireTime());
        data.put("merchant", "智慧旅游平台");
        String subject = "TICKET".equals(record.getOrderType()) ? "门票订单" : "酒店订单";
        data.put("subject", subject + " - " + record.getOrderNo());
        return Result.success(data);
    }

    @PostMapping("/confirm")
    public Result<Map<String, Object>> confirmPay(@RequestBody Map<String, Object> body) {
        String paymentNo = (String) body.get("paymentNo");
        Boolean success = body.get("success") == null ? true : (Boolean) body.get("success");
        if (paymentNo == null) {
            throw new BusinessException(ErrorCode.VAL_001, "paymentNo不能为空");
        }

        Map<String, Object> callback = mockPayGateway.generateCallback(paymentNo, success);
        String tradeNo = (String) callback.get("trade_no");

        PaymentRecord result = paymentService.handleCallback(paymentNo, tradeNo, success, callback.toString());

        Map<String, Object> response = new HashMap<>();
        response.put("paymentNo", result.getPaymentNo());
        response.put("status", result.getStatus());
        response.put("tradeNo", result.getTradeNo());
        response.put("message", "SUCCESS".equals(result.getStatus()) ? "支付成功" : "支付失败");
        return Result.success(response);
    }

    @PostMapping("/notify")
    public String asyncNotify(@RequestBody Map<String, Object> body) {
        String paymentNo = (String) body.get("payment_no");
        String tradeNo = (String) body.get("trade_no");
        String tradeStatus = (String) body.get("trade_status");
        if (paymentNo == null) return "FAIL";

        boolean success = "TRADE_SUCCESS".equals(tradeStatus);
        paymentService.handleCallback(paymentNo, tradeNo, success, body.toString());
        return "SUCCESS";
    }
}
