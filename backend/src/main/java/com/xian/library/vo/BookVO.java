package com.xian.library.vo;

import lombok.Data;

import java.util.List;

@Data
public class BookVO {

    private Long id;

    private String isbn;

    private String title;

    private String author;

    private String category;

    private String publisher;

    private Integer publishYear;

    private String summary;

    private Integer totalCopies;

    private Integer availableCopies;

    private List<CopyVO> copies;
}
