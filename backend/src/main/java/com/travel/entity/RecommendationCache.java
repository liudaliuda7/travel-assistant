package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("recommendation_cache")
public class RecommendationCache {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String recType;
    private String itemList;
    private String scoreList;
    private String algorithm;
    private LocalDateTime expireTime;
    private LocalDateTime createTime;
}
