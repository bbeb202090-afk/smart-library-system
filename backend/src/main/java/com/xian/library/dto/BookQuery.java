package com.xian.library.dto;

import lombok.Data;

@Data
public class BookQuery {

    private String keyword;

    private String author;

    private String isbn;

    private long page = 1;

    private long size = 10;

    public long safePage() {
        return Math.max(page, 1);
    }

    public long safeSize() {
        return Math.min(Math.max(size, 1), 100);
    }
}
