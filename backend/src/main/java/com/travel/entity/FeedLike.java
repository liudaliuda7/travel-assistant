package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("feed_like")
public class FeedLike {
    private Long id;
    private String feedType;
    private Long feedId;
    private Long userId;
    private LocalDateTime createTime;
}
