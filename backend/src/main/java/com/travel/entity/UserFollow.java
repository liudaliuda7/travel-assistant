package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_follow")
public class UserFollow {
    private Long id;
    private Long followerId;
    private Long followingId;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String followerNickname;
    @TableField(exist = false)
    private String followerAvatar;
    @TableField(exist = false)
    private String followingNickname;
    @TableField(exist = false)
    private String followingAvatar;
    @TableField(exist = false)
    private Boolean mutual;
}
