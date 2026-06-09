package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("points_record")
public class PointsRecord {
    private Long id;
    private Long userId;
    private Integer points;
    private String type;
    private String description;
    private String orderNo;
    private LocalDateTime createTime;
}
