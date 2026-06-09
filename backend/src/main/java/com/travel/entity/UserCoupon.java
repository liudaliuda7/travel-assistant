package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_coupon")
public class UserCoupon {
    private Long id;
    private Long userId;
    private Long couponId;
    private String status;
    private String usedOrderNo;
    private String usedOrderType;
    private LocalDateTime claimTime;
    private LocalDateTime useTime;

    @TableField(exist = false)
    private String couponName;
    @TableField(exist = false)
    private String couponType;
    @TableField(exist = false)
    private String couponCategory;
    @TableField(exist = false)
    private java.math.BigDecimal discountValue;
    @TableField(exist = false)
    private java.math.BigDecimal minAmount;
    @TableField(exist = false)
    private LocalDateTime endTime;
}
