package com.xian.library.vo;

import lombok.Data;

import java.util.List;

@Data
public class AreaGuideVO {

    private Long id;

    private Long floorId;

    private String name;

    private String kind;

    private String polygon;

    /** OPEN / RESTRICTED / CLOSED */
    private String openState;

    private String openReason;

    private String status;

    private List<RuleVO> rules;

    private List<ShelfVO> shelves;

    private List<FacilityVO> facilities;
}
