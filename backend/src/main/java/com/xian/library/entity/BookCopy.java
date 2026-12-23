package com.xian.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("book_copy")
public class BookCopy {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long bookId;

    private String barcode;

    private Long shelfId;

    /** AVAILABLE / BORROWED / MAINTENANCE */
    private String status;
}
