package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("trip_reminder")
public class TripReminder {
    private Long id;
    private Long userId;
    private Long planId;
    private String reminderType;
    private LocalDateTime remindTime;
    private String status;
    private LocalDateTime sentTime;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
