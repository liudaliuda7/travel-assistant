package com.travel.common;

import lombok.Data;

@Data
public class PageQuery {
    private Integer page = 1;
    private Integer size = 10;
    private String keyword;
    private String city;
    private Long typeId;
}
