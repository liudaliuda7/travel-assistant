package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("note_like")
public class NoteLike {
    private Long id;
    private Long noteId;
    private Long userId;
    private LocalDateTime createTime;
}
