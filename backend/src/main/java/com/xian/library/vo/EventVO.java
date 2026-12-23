package com.xian.library.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EventVO {

    private Long id;

    private Long areaId;

    private String areaName;

    private Long floorId;

    private String floorName;

    private String title;

    private String description;

    private LocalDateTime startsAt;

    private LocalDateTime endsAt;

    private String status;
}
