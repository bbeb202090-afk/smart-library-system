package com.xian.library.vo;

import lombok.Data;

@Data
public class PlaceVO {

    /** AREA / FACILITY */
    private String type;

    private Long id;

    private String name;

    private String kind;

    private Long floorId;

    private String floorName;

    private Long areaId;

    private String areaName;

    private String status;

    private String description;

    private Double x;

    private Double y;
}
