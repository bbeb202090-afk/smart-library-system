package com.xian.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("shelf")
public class Shelf {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long areaId;

    private String code;

    private Double x;

    private Double y;
}
