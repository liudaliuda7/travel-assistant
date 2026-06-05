package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("scenic_spot")
public class ScenicSpot {
    private Long id;
    private String name;
    private Long typeId;
    private String city;
    private String address;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private String cover;
    private String description;
    private BigDecimal ticketPrice;
    private String openTime;
    private String level;
    private BigDecimal rating;
    private Integer viewCount;
    private Integer status;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String typeName;
}
