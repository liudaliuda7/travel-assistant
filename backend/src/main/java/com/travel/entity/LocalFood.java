package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("local_food")
public class LocalFood {
    private Long id;
    private String name;
    private Long typeId;
    private String city;
    private String cover;
    private String description;
    private BigDecimal price;
    private Integer status;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String typeName;
}
