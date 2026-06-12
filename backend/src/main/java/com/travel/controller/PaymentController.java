package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.BusinessException;
import com.travel.common.CurrentUserHolder;
import com.travel.common.ErrorCode;
import com.travel.common.Result;
import com.travel.entity.*;
import com.travel.mapper.PaymentRecordMapper;
import com.travel.mapper.TicketOrderMapper;
import com.travel.mapper.HotelOrderMapper;
import com.travel.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/user/payment")
public class PaymentController {

    @Autowired private PaymentService paymentService;
    @Autowired private PaymentRecordMapper paymentRecordMapper;
    @Autowired private TicketOrderMapper ticketOrderMapper;
    @Autowired private HotelOrderMapper hotelOrderMapper;

    @PostMapping("/create")
    public Result<Map<String, String>> createPayment(@RequestBody Map<String, Object> body) {
        SysUser me = CurrentUserHolder.require();
        String orderNo = (String) body.get("orderNo");
        String orderType = (String) body.get("orderType");
        String payMethod = (String) body.get("payMethod");
        if (orderNo == null || orderType == null || payMethod == null) {
            throw new BusinessException(ErrorCode.VAL_001, "参数缺失");
        }
        if (!"ALIPAY".equals(payMethod) && !"WECHAT".equals(payMethod)) {
            throw new BusinessException(ErrorCode.VAL_001, "不支持的支付方式");
        }

        BigDecimal amount;
        if ("TICKET".equals(orderType)) {
            TicketOrder order = ticketOrderMapper.selectOne(
                    new QueryWrapper<TicketOrder>().eq("order_no", orderNo).eq("user_id", me.getId()));
            if (order == null) throw new BusinessException(ErrorCode.RES_004, "订单不存在");
            if (!"PENDING".equals(order.getStatus())) throw new BusinessException(ErrorCode.PAY_004, "订单状态不可支付");
            amount = order.getTotalPrice();
        } else {
            HotelOrder order = hotelOrderMapper.selectOne(
                    new QueryWrapper<HotelOrder>().eq("order_no", orderNo).eq("user_id", me.getId()));
            if (order == null) throw new BusinessException(ErrorCode.RES_004, "订单不存在");
            if (!"PENDING".equals(order.getStatus())) throw new BusinessException(ErrorCode.PAY_004, "订单状态不可支付");
            amount = order.getTotalPrice();
        }

        Map<String, String> result = paymentService.createPayment(orderNo, orderType, me.getId(), amount, payMethod);
        return Result.success(result);
    }

    @GetMapping("/status/{paymentNo}")
    public Result<Map<String, Object>> paymentStatus(@PathVariable String paymentNo) {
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
        data.put("createTime", record.getCreateTime());
        String subject = "TICKET".equals(record.getOrderType()) ? "门票订单" : "酒店订单";
        data.put("subject", subject + " - " + record.getOrderNo());
        data.put("merchant", "智慧旅游平台");
        if ("PENDING".equals(record.getStatus())) {
            Map<String, String> gatewayInfo = paymentService.getGatewayUrl(record);
            data.put("qrCode", gatewayInfo.get("qrCode"));
            data.put("codeUrl", gatewayInfo.get("codeUrl"));
            data.put("gateway", gatewayInfo.get("gateway"));
        }
        return Result.success(data);
    }

    @PostMapping("/refund")
    public Result<Void> requestRefund(@RequestBody Map<String, Object> body) {
        SysUser me = CurrentUserHolder.require();
        String orderNo = (String) body.get("orderNo");
        String orderType = (String) body.get("orderType");
        String reason = (String) body.get("reason");
        if (orderNo == null || orderType == null) {
            throw new BusinessException(ErrorCode.VAL_001, "参数缺失");
        }
        paymentService.requestRefund(orderNo, orderType, me.getId(), reason);
        return Result.success();
    }

    @GetMapping("/records")
    public Result<Page<PaymentRecord>> myPayments(@RequestParam(defaultValue = "1") long page,
                                                    @RequestParam(defaultValue = "10") long size) {
        SysUser me = CurrentUserHolder.require();
        Page<PaymentRecord> p = paymentRecordMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<PaymentRecord>().eq("user_id", me.getId()).orderByDesc("create_time"));
        return Result.success(p);
    }
}
