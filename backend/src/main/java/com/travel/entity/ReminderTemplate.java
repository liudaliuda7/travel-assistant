package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("reminder_template")
public class ReminderTemplate {
    private Long id;
    private String name;
    private String type;
    private String titleTemplate;
    private String contentTemplate;
    private Integer advanceMinutes;
    private Integer enabled;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
