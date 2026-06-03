package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("planning_room")
public class PlanningRoom {
    private Long id;
    private String roomCode;
    private String roomName;
    private Long ownerId;
    private Integer maxMembers;
    private String status;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String ownerName;
    @TableField(exist = false)
    private Integer memberCount;
}
