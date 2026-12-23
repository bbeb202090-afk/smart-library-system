package com.xian.library.vo;

import lombok.Data;

@Data
public class CopyVO {

    private Long id;

    private String barcode;

    private String status;

    private Long shelfId;

    private String shelfCode;

    private Long areaId;

    private String areaName;

    private Long floorId;

    private String floorName;

    private Double x;

    private Double y;
}
