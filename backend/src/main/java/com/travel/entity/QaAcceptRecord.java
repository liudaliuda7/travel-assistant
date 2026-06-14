package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("qa_accept_record")
public class QaAcceptRecord {
    private Long id;
    private Long questionId;
    private Long answerId;
    private Long userId;
    private Long answererId;
    private Integer pointsAwarded;
    private LocalDateTime createTime;
}
