package com.travel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("whiteboard_item")
public class WhiteboardItem {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long roomId;
    private Integer dayIndex;
    private String timeSlot;
    private String itemType;
    private Long itemId;
    private String itemName;
    private String itemCover;
    private Integer sortOrder;
    @Version
    private Integer version;
    private Long addedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
