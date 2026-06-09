package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("feed_comment")
public class FeedComment {
    private Long id;
    private String feedType;
    private Long feedId;
    private Long userId;
    private String content;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String nickname;
    @TableField(exist = false)
    private String avatar;
}
