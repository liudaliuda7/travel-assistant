package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("food_type")
public class FoodType {
    private Long id;
    private String name;
    private String description;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
