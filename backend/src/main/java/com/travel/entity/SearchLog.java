package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("search_log")
public class SearchLog {
    private Long id;
    private Long userId;
    private String keyword;
    private String resultTypes;
    private Integer resultCount;
    private String ip;
    private LocalDateTime createTime;
}
