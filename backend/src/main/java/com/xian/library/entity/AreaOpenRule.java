package com.xian.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalTime;

@Data
@TableName("area_open_rule")
public class AreaOpenRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long areaId;

    /** 1=周一 ... 7=周日；0=每天 */
    private Integer weekday;

    private LocalTime startTime;

    private LocalTime endTime;

    /** ALL / READER / LIBRARIAN */
    private String accessRole;
}
