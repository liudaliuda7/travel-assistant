package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("refund_record")
public class RefundRecord {
    private Long id;
    private String refundNo;
    private String paymentNo;
    private String orderNo;
    private String orderType;
    private Long userId;
    private BigDecimal amount;
    private String reason;
    private String status;
    private String adminRemark;
    private String refundTradeNo;
    private LocalDateTime createTime;
    private LocalDateTime processTime;

    @TableField(exist = false)
    private String username;
}
