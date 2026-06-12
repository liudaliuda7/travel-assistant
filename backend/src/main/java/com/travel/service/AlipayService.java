package com.travel.service;

import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.AlipayConfig;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.domain.AlipayTradePrecreateModel;
import com.alipay.api.domain.AlipayTradeRefundModel;
import com.alipay.api.domain.AlipayTradeQueryModel;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePrecreateRequest;
import com.alipay.api.request.AlipayTradeRefundRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.response.AlipayTradePrecreateResponse;
import com.alipay.api.response.AlipayTradeRefundResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
public class AlipayService {

    private static final Logger log = LoggerFactory.getLogger(AlipayService.class);

    @Autowired
    private com.travel.config.AlipayConfig alipayConfig;

    private AlipayClient alipayClient;

    @PostConstruct
    public void init() {
        try {
            String privateKey = formatPrivateKey(alipayConfig.getPrivateKey());
            if (privateKey == null || privateKey.length() < 200) {
                log.warn("Alipay private key too short ({} chars), falling back to mock", privateKey == null ? 0 : privateKey.length());
                return;
            }
            AlipayConfig config = new AlipayConfig();
            config.setServerUrl(alipayConfig.getGatewayUrl());
            config.setAppId(alipayConfig.getAppId());
            config.setPrivateKey(privateKey);
            config.setAlipayPublicKey(formatPublicKey(alipayConfig.getAlipayPublicKey()));
            config.setFormat(alipayConfig.getFormat());
            config.setCharset(alipayConfig.getCharset());
            config.setSignType(alipayConfig.getSignType());
            alipayClient = new DefaultAlipayClient(config);
            log.info("Alipay sandbox client initialized, appId={}", alipayConfig.getAppId());
        } catch (Exception e) {
            log.warn("Alipay client initialization failed, falling back to mock: {}", e.getMessage());
        }
    }

    private String formatPrivateKey(String key) {
        if (key == null || key.isEmpty()) return key;
        String trimmed = key.trim();
        if (trimmed.startsWith("-----BEGIN ")) return trimmed;
        StringBuilder sb = new StringBuilder();
        sb.append("-----BEGIN PRIVATE KEY-----\n");
        for (int i = 0; i < trimmed.length(); i += 64) {
            sb.append(trimmed, i, Math.min(i + 64, trimmed.length())).append("\n");
        }
        sb.append("-----END PRIVATE KEY-----");
        return sb.toString();
    }

    private String formatPublicKey(String key) {
        if (key == null || key.isEmpty()) return key;
        String trimmed = key.trim();
        if (trimmed.startsWith("-----BEGIN ")) return trimmed;
        StringBuilder sb = new StringBuilder();
        sb.append("-----BEGIN PUBLIC KEY-----\n");
        for (int i = 0; i < trimmed.length(); i += 64) {
            sb.append(trimmed, i, Math.min(i + 64, trimmed.length())).append("\n");
        }
        sb.append("-----END PUBLIC KEY-----");
        return sb.toString();
    }

    public Map<String, String> createPrecreateOrder(String paymentNo, BigDecimal amount, String subject) {
        Map<String, String> result = new HashMap<>();
        result.put("paymentNo", paymentNo);

        if (alipayClient == null) {
            result.put("qrCode", "https://qr.alipay.com/fallback_" + paymentNo);
            result.put("gateway", "ALIPAY_SANDBOX_FALLBACK");
            return result;
        }

        try {
            AlipayTradePrecreateRequest request = new AlipayTradePrecreateRequest();
            request.setNotifyUrl(alipayConfig.getNotifyUrl());

            AlipayTradePrecreateModel model = new AlipayTradePrecreateModel();
            model.setOutTradeNo(paymentNo);
            model.setTotalAmount(amount.toPlainString());
            model.setSubject(subject);
            model.setTimeoutExpress("30m");
            request.setBizModel(model);

            AlipayTradePrecreateResponse response = alipayClient.execute(request);
            if (response.isSuccess()) {
                result.put("qrCode", response.getQrCode());
                result.put("gateway", "ALIPAY_SANDBOX");
                log.info("Alipay precreate success, paymentNo={}, qrCode={}", paymentNo, response.getQrCode());
            } else {
                log.warn("Alipay precreate failed: code={}, msg={}", response.getCode(), response.getMsg());
                result.put("qrCode", "https://qr.alipay.com/fallback_" + paymentNo);
                result.put("gateway", "ALIPAY_SANDBOX_FALLBACK");
                result.put("errorMsg", response.getSubMsg());
            }
        } catch (Exception e) {
            log.error("Alipay API error: {}", e.getMessage());
            result.put("qrCode", "https://qr.alipay.com/fallback_" + paymentNo);
            result.put("gateway", "ALIPAY_SANDBOX_FALLBACK");
        }
        return result;
    }

    public Map<String, Object> queryTrade(String paymentNo) {
        Map<String, Object> result = new HashMap<>();
        if (alipayClient == null) {
            result.put("success", false);
            result.put("reason", "client not initialized");
            return result;
        }

        try {
            AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
            AlipayTradeQueryModel model = new AlipayTradeQueryModel();
            model.setOutTradeNo(paymentNo);
            request.setBizModel(model);

            AlipayTradeQueryResponse response = alipayClient.execute(request);
            if (response.isSuccess()) {
                result.put("success", true);
                result.put("tradeStatus", response.getTradeStatus());
                result.put("tradeNo", response.getTradeNo());
                result.put("totalAmount", response.getTotalAmount());
            } else {
                result.put("success", false);
                result.put("reason", response.getSubMsg());
            }
        } catch (AlipayApiException e) {
            result.put("success", false);
            result.put("reason", e.getMessage());
        }
        return result;
    }

    public Map<String, Object> refund(String paymentNo, String refundNo, BigDecimal refundAmount, String reason) {
        Map<String, Object> result = new HashMap<>();
        if (alipayClient == null) {
            result.put("success", true);
            result.put("refundTradeNo", "ALIPAY_REFUND_FALLBACK_" + refundNo);
            return result;
        }

        try {
            AlipayTradeRefundRequest request = new AlipayTradeRefundRequest();
            AlipayTradeRefundModel model = new AlipayTradeRefundModel();
            model.setOutTradeNo(paymentNo);
            model.setRefundAmount(refundAmount.toPlainString());
            model.setRefundReason(reason != null ? reason : "用户退款");
            model.setOutRequestNo(refundNo);
            request.setBizModel(model);

            AlipayTradeRefundResponse response = alipayClient.execute(request);
            if (response.isSuccess()) {
                result.put("success", true);
                result.put("refundTradeNo", response.getTradeNo());
                result.put("refundFee", response.getRefundFee());
                log.info("Alipay refund success, paymentNo={}, refundNo={}", paymentNo, refundNo);
            } else {
                log.warn("Alipay refund failed: {}", response.getSubMsg());
                result.put("success", false);
                result.put("reason", response.getSubMsg());
            }
        } catch (AlipayApiException e) {
            log.error("Alipay refund error: {}", e.getMessage());
            result.put("success", false);
            result.put("reason", e.getMessage());
        }
        return result;
    }

    public boolean verifyNotify(Map<String, String> params) {
        try {
            return AlipaySignature.rsaCheckV1(params, alipayConfig.getAlipayPublicKey(),
                    alipayConfig.getCharset(), alipayConfig.getSignType());
        } catch (AlipayApiException e) {
            log.error("Alipay notify signature verify failed: {}", e.getMessage());
            return false;
        }
    }
}
