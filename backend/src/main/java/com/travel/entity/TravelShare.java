package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("travel_share")
public class TravelShare {
    private Long id;
    private Long userId;
    private String title;
    private String cover;
    private String city;
    private String content;
    private Integer likeCount;
    private Integer viewCount;
    private Integer status;
    private Integer auditStatus;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String username;
    @TableField(exist = false)
    private String nickname;
}
