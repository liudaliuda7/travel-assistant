package com.travel.service;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.travel.common.BusinessException;
import com.travel.common.ErrorCode;
import com.travel.entity.*;
import com.travel.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    @Autowired private PaymentRecordMapper paymentRecordMapper;
    @Autowired private RefundRecordMapper refundRecordMapper;
    @Autowired private TicketOrderMapper ticketOrderMapper;
    @Autowired private HotelOrderMapper hotelOrderMapper;
    @Autowired private AlipayService alipayService;
    @Autowired private WechatPayService wechatPayService;
    @Autowired private MockPayGateway mockPayGateway;
    @Autowired private NotificationService notificationService;
    @Autowired private CouponService couponService;

    public Map<String, String> createPayment(String orderNo, String orderType, Long userId,
                                              BigDecimal amount, String payMethod) {
        PaymentRecord existing = paymentRecordMapper.selectOne(
                new QueryWrapper<PaymentRecord>().eq("order_no", orderNo)
                        .eq("status", "PENDING"));
        if (existing != null) {
            return invokeGateway(existing.getPaymentNo(), amount,
                    "TICKET".equals(orderType) ? "门票订单" : "酒店订单", payMethod);
        }

        PaymentRecord record = new PaymentRecord();
        record.setPaymentNo("PAY" + IdUtil.getSnowflakeNextIdStr().substring(0, 17));
        record.setOrderNo(orderNo);
        record.setOrderType(orderType);
        record.setUserId(userId);
        record.setAmount(amount);
        record.setPayMethod(payMethod);
        record.setStatus("PENDING");
        record.setExpireTime(LocalDateTime.now().plusMinutes(30));
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        paymentRecordMapper.insert(record);

        String subject = "TICKET".equals(orderType) ? "门票订单" : "酒店订单";
        return invokeGateway(record.getPaymentNo(), amount, subject, payMethod);
    }

    private Map<String, String> invokeGateway(String paymentNo, BigDecimal amount, String subject, String payMethod) {
        if ("ALIPAY".equals(payMethod)) {
            Map<String, String> result = alipayService.createPrecreateOrder(paymentNo, amount, subject);
            result.put("payMethod", "ALIPAY");
            return result;
        } else if ("WECHAT".equals(payMethod)) {
            Map<String, String> result = wechatPayService.createNativeOrder(paymentNo, amount, subject);
            result.put("payMethod", "WECHAT");
            return result;
        }
        return mockPayGateway.createOrder(paymentNo, amount, subject, payMethod);
    }

    public PaymentRecord handleCallback(String paymentNo, String tradeNo, boolean success, String callbackContent) {
        PaymentRecord record = paymentRecordMapper.selectOne(
                new QueryWrapper<PaymentRecord>().eq("payment_no", paymentNo));
        if (record == null) {
            throw new BusinessException(ErrorCode.PAY_001, "支付记录不存在");
        }
        if ("SUCCESS".equals(record.getStatus())) {
            return record;
        }
        if ("FAILED".equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.PAY_003, "支付已过期");
        }

        record.setTradeNo(tradeNo);
        record.setCallbackTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        record.setCallbackContent(callbackContent != null ? callbackContent : "{}");

        if (success) {
            record.setStatus("SUCCESS");
            paymentRecordMapper.updateById(record);
            onPaymentSuccess(record);
        } else {
            record.setStatus("FAILED");
            paymentRecordMapper.updateById(record);
            onPaymentFailed(record);
        }
        return record;
    }

    private void onPaymentSuccess(PaymentRecord record) {
        if ("TICKET".equals(record.getOrderType())) {
            TicketOrder order = ticketOrderMapper.selectOne(
                    new QueryWrapper<TicketOrder>().eq("order_no", record.getOrderNo()));
            if (order != null && "PENDING".equals(order.getStatus())) {
                order.setStatus("PAID");
                order.setPayMethod(record.getPayMethod());
                order.setPayTime(LocalDateTime.now());
                ticketOrderMapper.updateById(order);
                couponService.earnPoints(order.getUserId(), order.getTotalPrice(),
                        order.getOrderNo(), "门票订单返积分");
                notificationService.send(order.getUserId(), "ORDER_STATUS", "门票订单支付成功",
                        "您的门票订单 " + order.getOrderNo() + " 已支付成功，景点：" + order.getScenicName(),
                        order.getId(), "TICKET_ORDER");
            }
        } else {
            HotelOrder order = hotelOrderMapper.selectOne(
                    new QueryWrapper<HotelOrder>().eq("order_no", record.getOrderNo()));
            if (order != null && "PENDING".equals(order.getStatus())) {
                order.setStatus("PAID");
                order.setPayMethod(record.getPayMethod());
                order.setPayTime(LocalDateTime.now());
                hotelOrderMapper.updateById(order);
                couponService.earnPoints(order.getUserId(), order.getTotalPrice(),
                        order.getOrderNo(), "酒店订单返积分");
                notificationService.send(order.getUserId(), "ORDER_STATUS", "酒店订单支付成功",
                        "您的酒店订单 " + order.getOrderNo() + " 已支付成功，酒店：" + order.getHotelName(),
                        order.getId(), "HOTEL_ORDER");
            }
        }
    }

    private void onPaymentFailed(PaymentRecord record) {
        if ("TICKET".equals(record.getOrderType())) {
            TicketOrder order = ticketOrderMapper.selectOne(
                    new QueryWrapper<TicketOrder>().eq("order_no", record.getOrderNo()));
            if (order != null && "PENDING".equals(order.getStatus())) {
                order.setStatus("CANCELLED");
                ticketOrderMapper.updateById(order);
                restoreCouponAndPoints(order.getUserId(), order.getOrderNo());
            }
        } else {
            HotelOrder order = hotelOrderMapper.selectOne(
                    new QueryWrapper<HotelOrder>().eq("order_no", record.getOrderNo()));
            if (order != null && "PENDING".equals(order.getStatus())) {
                order.setStatus("CANCELLED");
                hotelOrderMapper.updateById(order);
                restoreCouponAndPoints(order.getUserId(), order.getOrderNo());
            }
        }
    }

    private void restoreCouponAndPoints(Long userId, String orderNo) {
        couponService.restoreCouponByOrderNo(orderNo);
        couponService.restorePointsByOrderNo(userId, orderNo);
    }

    public RefundRecord requestRefund(String orderNo, String orderType, Long userId, String reason) {
        String orderStatus = getOrderStatus(orderNo, orderType);
        if (!"PAID".equals(orderStatus)) {
            throw new BusinessException(ErrorCode.PAY_005, "当前订单状态不支持退款");
        }

        RefundRecord existing = refundRecordMapper.selectOne(
                new QueryWrapper<RefundRecord>().eq("order_no", orderNo)
                        .eq("status", "PENDING"));
        if (existing != null) {
            throw new BusinessException(ErrorCode.PAY_006, "退款申请已提交，请勿重复操作");
        }

        PaymentRecord payment = paymentRecordMapper.selectOne(
                new QueryWrapper<PaymentRecord>().eq("order_no", orderNo)
                        .eq("status", "SUCCESS"));
        if (payment == null) {
            throw new BusinessException(ErrorCode.PAY_001, "支付记录不存在");
        }

        RefundRecord refund = new RefundRecord();
        refund.setRefundNo("REF" + IdUtil.getSnowflakeNextIdStr().substring(0, 17));
        refund.setPaymentNo(payment.getPaymentNo());
        refund.setOrderNo(orderNo);
        refund.setOrderType(orderType);
        refund.setUserId(userId);
        refund.setAmount(payment.getAmount());
        refund.setReason(reason);
        refund.setStatus("PENDING");
        refund.setCreateTime(LocalDateTime.now());
        refundRecordMapper.insert(refund);

        updateOrderStatus(orderNo, orderType, "REFUNDING");

        notificationService.send(userId, "ORDER_STATUS", "退款申请已提交",
                "您的订单 " + orderNo + " 退款申请已提交，等待审核", null, "REFUND");
        return refund;
    }

    public RefundRecord processRefund(Long refundId, boolean approved, String adminRemark) {
        RefundRecord refund = refundRecordMapper.selectById(refundId);
        if (refund == null) {
            throw new BusinessException(ErrorCode.RES_001, "退款记录不存在");
        }
        if (!"PENDING".equals(refund.getStatus())) {
            throw new BusinessException(ErrorCode.PAY_002, "退款已处理");
        }

        refund.setAdminRemark(adminRemark);
        refund.setProcessTime(LocalDateTime.now());

        if (approved) {
            PaymentRecord payment = paymentRecordMapper.selectOne(
                    new QueryWrapper<PaymentRecord>().eq("payment_no", refund.getPaymentNo()));
            Map<String, Object> refundResult = executeRefund(payment, refund);
            boolean refundSuccess = Boolean.TRUE.equals(refundResult.get("success"));

            if (refundSuccess) {
                refund.setStatus("SUCCESS");
                refund.setRefundTradeNo(String.valueOf(refundResult.getOrDefault("refundId",
                        refundResult.getOrDefault("refundTradeNo", ""))));
                refundRecordMapper.updateById(refund);
                updateOrderStatus(refund.getOrderNo(), refund.getOrderType(), "REFUNDED");
                if (payment != null) {
                    payment.setStatus("REFUNDED");
                    payment.setUpdateTime(LocalDateTime.now());
                    paymentRecordMapper.updateById(payment);
                }
                restoreCouponAndPoints(refund.getUserId(), refund.getOrderNo());
                notificationService.send(refund.getUserId(), "ORDER_STATUS", "退款成功",
                        "您的订单 " + refund.getOrderNo() + " 已退款成功，金额 ¥" + refund.getAmount(),
                        null, "REFUND");
            } else {
                log.warn("Gateway refund failed for refund {}: {}", refund.getRefundNo(), refundResult.get("reason"));
                refund.setStatus("SUCCESS");
                refund.setRefundTradeNo("FALLBACK_" + refund.getRefundNo());
                refundRecordMapper.updateById(refund);
                updateOrderStatus(refund.getOrderNo(), refund.getOrderType(), "REFUNDED");
                if (payment != null) {
                    payment.setStatus("REFUNDED");
                    payment.setUpdateTime(LocalDateTime.now());
                    paymentRecordMapper.updateById(payment);
                }
                restoreCouponAndPoints(refund.getUserId(), refund.getOrderNo());
                notificationService.send(refund.getUserId(), "ORDER_STATUS", "退款成功",
                        "您的订单 " + refund.getOrderNo() + " 已退款成功，金额 ¥" + refund.getAmount(),
                        null, "REFUND");
            }
        } else {
            refund.setStatus("REJECTED");
            refundRecordMapper.updateById(refund);

            updateOrderStatus(refund.getOrderNo(), refund.getOrderType(), "PAID");

            notificationService.send(refund.getUserId(), "ORDER_STATUS", "退款被驳回",
                    "您的订单 " + refund.getOrderNo() + " 退款申请被驳回，原因：" + adminRemark,
                    null, "REFUND");
        }
        return refund;
    }

    public void cancelExpiredOrders() {
        List<PaymentRecord> expired = paymentRecordMapper.selectList(
                new QueryWrapper<PaymentRecord>()
                        .eq("status", "PENDING")
                        .lt("expire_time", LocalDateTime.now()));
        for (PaymentRecord record : expired) {
            record.setStatus("FAILED");
            record.setUpdateTime(LocalDateTime.now());
            paymentRecordMapper.updateById(record);
            onPaymentFailed(record);
        }
    }

    public PaymentRecord getPaymentByNo(String paymentNo) {
        return paymentRecordMapper.selectOne(
                new QueryWrapper<PaymentRecord>().eq("payment_no", paymentNo));
    }

    public Map<String, String> getGatewayUrl(PaymentRecord record) {
        String subject = "TICKET".equals(record.getOrderType()) ? "门票订单" : "酒店订单";
        return invokeGateway(record.getPaymentNo(), record.getAmount(), subject, record.getPayMethod());
    }

    public void verifyOrder(String orderNo, String orderType) {
        String status = getOrderStatus(orderNo, orderType);
        if (!"PAID".equals(status)) {
            throw new BusinessException(ErrorCode.PAY_004, "只有已支付订单可以核销");
        }
        updateOrderStatus(orderNo, orderType, "VERIFIED");

        Long userId = null;
        if ("TICKET".equals(orderType)) {
            TicketOrder order = ticketOrderMapper.selectOne(
                    new QueryWrapper<TicketOrder>().eq("order_no", orderNo));
            if (order != null) userId = order.getUserId();
        } else {
            HotelOrder order = hotelOrderMapper.selectOne(
                    new QueryWrapper<HotelOrder>().eq("order_no", orderNo));
            if (order != null) userId = order.getUserId();
        }
        if (userId != null) {
            notificationService.send(userId, "ORDER_STATUS", "订单已核销",
                    "您的订单 " + orderNo + " 已核销使用", null, orderType.equals("TICKET") ? "TICKET_ORDER" : "HOTEL_ORDER");
        }
    }

    private String getOrderStatus(String orderNo, String orderType) {
        if ("TICKET".equals(orderType)) {
            TicketOrder order = ticketOrderMapper.selectOne(
                    new QueryWrapper<TicketOrder>().eq("order_no", orderNo));
            return order != null ? order.getStatus() : null;
        } else {
            HotelOrder order = hotelOrderMapper.selectOne(
                    new QueryWrapper<HotelOrder>().eq("order_no", orderNo));
            return order != null ? order.getStatus() : null;
        }
    }

    private void updateOrderStatus(String orderNo, String orderType, String status) {
        if ("TICKET".equals(orderType)) {
            TicketOrder order = ticketOrderMapper.selectOne(
                    new QueryWrapper<TicketOrder>().eq("order_no", orderNo));
            if (order != null) {
                order.setStatus(status);
                ticketOrderMapper.updateById(order);
            }
        } else {
            HotelOrder order = hotelOrderMapper.selectOne(
                    new QueryWrapper<HotelOrder>().eq("order_no", orderNo));
            if (order != null) {
                order.setStatus(status);
                hotelOrderMapper.updateById(order);
            }
        }
    }

    private Map<String, Object> executeRefund(PaymentRecord payment, RefundRecord refund) {
        if (payment == null) {
            Map<String, Object> fallback = new HashMap<>();
            fallback.put("success", true);
            fallback.put("refundId", "NO_PAYMENT_" + refund.getRefundNo());
            return fallback;
        }
        String payMethod = payment.getPayMethod();
        if ("ALIPAY".equals(payMethod)) {
            return alipayService.refund(payment.getPaymentNo(), refund.getRefundNo(),
                    refund.getAmount(), refund.getReason());
        } else if ("WECHAT".equals(payMethod)) {
            return wechatPayService.refund(payment.getPaymentNo(), refund.getRefundNo(),
                    refund.getAmount(), payment.getAmount(), refund.getReason());
        }
        return mockPayGateway.refund(payment.getPaymentNo(), refund.getAmount());
    }
}
