package com.xian.library.vo;

import lombok.Data;

import java.util.List;

@Data
public class FloorGuideVO {

    private FloorVO floor;

    private List<AreaGuideVO> areas;
}
