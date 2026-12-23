package com.xian.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("library_user")
public class LibraryUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String readerNo;

    private String name;

    private String passwordHash;

    /** READER / LIBRARIAN */
    private String role;

    private LocalDateTime createdAt;
}
