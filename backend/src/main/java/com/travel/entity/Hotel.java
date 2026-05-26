package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("hotel")
public class Hotel {
    private Long id;
    private String name;
    private String city;
    private String address;
    private String cover;
    private String description;
    private Integer star;
    private BigDecimal price;
    private BigDecimal rating;
    private Integer status;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
