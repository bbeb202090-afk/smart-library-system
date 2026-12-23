package com.xian.library.vo;

import lombok.Data;

import java.time.LocalTime;

@Data
public class RuleVO {

    private Long id;

    private Integer weekday;

    private LocalTime startTime;

    private LocalTime endTime;

    private String accessRole;
}
