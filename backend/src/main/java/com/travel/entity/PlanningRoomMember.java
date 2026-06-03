package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("planning_room_member")
public class PlanningRoomMember {
    private Long id;
    private Long roomId;
    private Long userId;
    private String role;
    private LocalDateTime joinTime;

    @TableField(exist = false)
    private String nickname;
    @TableField(exist = false)
    private String avatar;
}
