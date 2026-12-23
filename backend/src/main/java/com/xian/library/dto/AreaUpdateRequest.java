package com.xian.library.dto;

import lombok.Data;

@Data
public class AreaUpdateRequest {

    private String name;

    private String kind;

    private String polygon;

    /** OPEN / CLOSED */
    private String status;
}
