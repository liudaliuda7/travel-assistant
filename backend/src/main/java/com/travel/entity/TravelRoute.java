package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("travel_route")
public class TravelRoute {
    private Long id;
    private String title;
    private String cover;
    private String city;
    private Integer days;
    private BigDecimal price;
    private String description;
    private String detail;
    private BigDecimal rating;
    private Integer viewCount;
    private Integer status;
    private String source;
    private Integer aiGenerated;
    private Integer auditStatus;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
