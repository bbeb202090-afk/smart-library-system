package com.xian.library.dto;

import lombok.Data;

@Data
public class CopySaveRequest {

    private Long bookId;

    private String barcode;

    private Long shelfId;

    /** AVAILABLE / BORROWED / MAINTENANCE */
    private String status;
}
