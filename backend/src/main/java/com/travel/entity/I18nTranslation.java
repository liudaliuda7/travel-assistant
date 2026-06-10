package com.travel.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("i18n_translation")
public class I18nTranslation {
    private Long id;
    private String locale;
    private String messageKey;
    private String messageValue;
    private LocalDateTime updateTime;
}
