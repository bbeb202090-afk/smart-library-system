package com.xian.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("library_event")
public class LibraryEvent {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long areaId;

    private String title;

    private String description;

    private LocalDateTime startsAt;

    private LocalDateTime endsAt;

    /** PUBLISHED / DRAFT / CANCELLED */
    private String status;
}
