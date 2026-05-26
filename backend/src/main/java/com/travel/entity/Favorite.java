package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("favorite")
public class Favorite {
    private Long id;
    private Long userId;
    private String targetType;
    private Long targetId;
    private String targetName;
    private String targetCover;
    private LocalDateTime createTime;
}
