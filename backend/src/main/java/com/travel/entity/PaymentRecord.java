package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("payment_record")
public class PaymentRecord {
    private Long id;
    private String paymentNo;
    private String orderNo;
    private String orderType;
    private Long userId;
    private BigDecimal amount;
    private String payMethod;
    private String status;
    private String tradeNo;
    private LocalDateTime callbackTime;
    private String callbackContent;
    private LocalDateTime expireTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String username;
}
