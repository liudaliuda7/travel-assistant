package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("user_profile_tag")
public class UserProfileTag {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String cityPreference;
    private String typePreference;
    private String budgetLevel;
    private BigDecimal avgBudget;
    private String travelStyle;
    private LocalDateTime updateTime;
}
