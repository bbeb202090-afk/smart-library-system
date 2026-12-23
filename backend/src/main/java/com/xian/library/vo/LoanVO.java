package com.xian.library.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class LoanVO {

    private Long id;

    private Long readerId;

    private String readerNo;

    private String readerName;

    private Long copyId;

    private String barcode;

    private Long bookId;

    private String bookTitle;

    private LocalDateTime borrowedAt;

    private LocalDateTime dueAt;

    private LocalDateTime returnedAt;

    private Boolean overdue;

    /** ON_LOAN / OVERDUE / RETURNED */
    private String status;
}
