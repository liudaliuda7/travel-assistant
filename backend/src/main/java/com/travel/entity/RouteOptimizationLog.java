package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("route_optimization_log")
public class RouteOptimizationLog {
    private Long id;
    private Long userId;
    private String city;
    private String spotIds;
    private String optimizedOrder;
    private BigDecimal totalDistance;
    private Integer totalDuration;
    private LocalDateTime createTime;
}
