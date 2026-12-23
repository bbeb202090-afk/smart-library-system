package com.xian.library.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class BookSaveRequest {

    @NotBlank(message = "ISBN 不能为空")
    private String isbn;

    @NotBlank(message = "书名不能为空")
    private String title;

    @NotBlank(message = "作者不能为空")
    private String author;

    private String category;

    private String publisher;

    private Integer publishYear;

    private String summary;
}
