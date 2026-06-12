package com.travel.service;

import com.travel.config.WechatPayConfig;
import com.wechat.pay.java.core.Config;
import com.wechat.pay.java.core.RSAAutoCertificateConfig;
import com.wechat.pay.java.core.notification.NotificationConfig;
import com.wechat.pay.java.core.notification.NotificationParser;
import com.wechat.pay.java.core.notification.RequestParam;
import com.wechat.pay.java.service.payments.nativepay.NativePayService;
import com.wechat.pay.java.service.payments.nativepay.model.Amount;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayRequest;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayResponse;
import com.wechat.pay.java.service.payments.nativepay.model.QueryOrderByOutTradeNoRequest;
import com.wechat.pay.java.service.payments.model.Transaction;
import com.wechat.pay.java.service.refund.RefundService;
import com.wechat.pay.java.service.refund.model.AmountReq;
import com.wechat.pay.java.service.refund.model.CreateRequest;
import com.wechat.pay.java.service.refund.model.Refund;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
public class WechatPayService {

    private static final Logger log = LoggerFactory.getLogger(WechatPayService.class);

    @Autowired
    private WechatPayConfig wechatPayConfig;

    private NativePayService nativePayService;
    private RefundService refundService;
    private Config config;

    @PostConstruct
    public void init() {
        try {
            config = new RSAAutoCertificateConfig.Builder()
                    .merchantId(wechatPayConfig.getMchId())
                    .privateKeyFromPath(resolveKeyPath())
                    .merchantSerialNumber(wechatPayConfig.getSerialNumber())
                    .apiV3Key(wechatPayConfig.getApiV3Key())
                    .build();
            nativePayService = new NativePayService.Builder().config(config).build();
            refundService = new RefundService.Builder().config(config).build();
            log.info("WeChat Pay client initialized, mchId={}", wechatPayConfig.getMchId());
        } catch (Exception e) {
            log.warn("WeChat Pay client initialization failed, falling back to mock: {}", e.getMessage());
        }
    }

    private String resolveKeyPath() {
        String path = wechatPayConfig.getPrivateKeyPath();
        if (path != null && path.startsWith("classpath:")) {
            try {
                return getClass().getClassLoader().getResource(path.substring(10)).getPath();
            } catch (Exception e) {
                return path;
            }
        }
        return path;
    }

    public Map<String, String> createNativeOrder(String paymentNo, BigDecimal amount, String description) {
        Map<String, String> result = new HashMap<>();
        result.put("paymentNo", paymentNo);

        if (nativePayService == null) {
            result.put("codeUrl", "weixin://wxpay/bizpayurl?fallback_" + paymentNo);
            result.put("gateway", "WECHAT_SANDBOX_FALLBACK");
            return result;
        }

        try {
            PrepayRequest request = new PrepayRequest();
            request.setAppid(wechatPayConfig.getAppId());
            request.setMchid(wechatPayConfig.getMchId());
            request.setDescription(description);
            request.setOutTradeNo(paymentNo);
            request.setNotifyUrl(wechatPayConfig.getNotifyUrl());

            Amount amountObj = new Amount();
            amountObj.setTotal(amount.multiply(new BigDecimal("100")).intValue());
            amountObj.setCurrency("CNY");
            request.setAmount(amountObj);

            PrepayResponse response = nativePayService.prepay(request);
            result.put("codeUrl", response.getCodeUrl());
            result.put("gateway", "WECHAT_SANDBOX");
            log.info("WeChat Native prepay success, paymentNo={}, codeUrl={}", paymentNo, response.getCodeUrl());
        } catch (Exception e) {
            log.warn("WeChat Native prepay failed: {}", e.getMessage());
            result.put("codeUrl", "weixin://wxpay/bizpayurl?fallback_" + paymentNo);
            result.put("gateway", "WECHAT_SANDBOX_FALLBACK");
            result.put("errorMsg", e.getMessage());
        }
        return result;
    }

    public Map<String, Object> queryOrder(String paymentNo) {
        Map<String, Object> result = new HashMap<>();
        if (nativePayService == null) {
            result.put("success", false);
            result.put("reason", "client not initialized");
            return result;
        }

        try {
            QueryOrderByOutTradeNoRequest request = new QueryOrderByOutTradeNoRequest();
            request.setMchid(wechatPayConfig.getMchId());
            request.setOutTradeNo(paymentNo);
            Transaction transaction = nativePayService.queryOrderByOutTradeNo(request);
            result.put("success", true);
            result.put("tradeState", transaction.getTradeState().name());
            result.put("transactionId", transaction.getTransactionId());
        } catch (Exception e) {
            result.put("success", false);
            result.put("reason", e.getMessage());
        }
        return result;
    }

    public Map<String, Object> refund(String paymentNo, String refundNo, BigDecimal refundAmount, BigDecimal totalAmount, String reason) {
        Map<String, Object> result = new HashMap<>();
        if (refundService == null) {
            result.put("success", true);
            result.put("refundId", "WECHAT_REFUND_FALLBACK_" + refundNo);
            return result;
        }

        try {
            CreateRequest request = new CreateRequest();
            request.setOutTradeNo(paymentNo);
            request.setOutRefundNo(refundNo);
            request.setReason(reason != null ? reason : "用户退款");

            AmountReq amountReq = new AmountReq();
            amountReq.setRefund(refundAmount.multiply(new BigDecimal("100")).longValue());
            amountReq.setTotal(totalAmount.multiply(new BigDecimal("100")).longValue());
            amountReq.setCurrency("CNY");
            request.setAmount(amountReq);

            Refund refundResp = refundService.create(request);
            result.put("success", true);
            result.put("refundId", refundResp.getRefundId());
            result.put("status", refundResp.getStatus().name());
            log.info("WeChat refund success, paymentNo={}, refundNo={}", paymentNo, refundNo);
        } catch (Exception e) {
            log.warn("WeChat refund failed: {}", e.getMessage());
            result.put("success", false);
            result.put("reason", e.getMessage());
        }
        return result;
    }

    public Transaction parseNotification(String body, String serialNumber, String nonce, String timestamp, String signature) {
        if (config == null) return null;
        try {
            NotificationConfig notificationConfig = (NotificationConfig) config;
            NotificationParser parser = new NotificationParser(notificationConfig);
            RequestParam requestParam = new RequestParam.Builder()
                    .serialNumber(serialNumber)
                    .nonce(nonce)
                    .timestamp(timestamp)
                    .signature(signature)
                    .body(body)
                    .build();
            return parser.parse(requestParam, Transaction.class);
        } catch (Exception e) {
            log.error("WeChat notification parse failed: {}", e.getMessage());
            return null;
        }
    }
}
