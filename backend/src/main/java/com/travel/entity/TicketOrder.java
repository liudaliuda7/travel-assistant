package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("ticket_order")
public class TicketOrder {
    private Long id;
    private String orderNo;
    private Long userId;
    private Long scenicId;
    private String scenicName;
    private LocalDate visitDate;
    private Integer num;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
    private String contactName;
    private String contactPhone;
    private String status;
    private String payMethod;
    private LocalDateTime payTime;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String username;
    @TableField(exist = false)
    private String paymentNo;
}
