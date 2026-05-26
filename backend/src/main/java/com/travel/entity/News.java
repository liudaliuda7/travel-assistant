package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("news")
public class News {
    private Long id;
    private String title;
    private String cover;
    private String summary;
    private String content;
    private String author;
    private Integer viewCount;
    private Integer status;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
