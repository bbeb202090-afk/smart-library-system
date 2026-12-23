package com.xian.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("facility")
public class Facility {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long areaId;

    private String name;

    /** PRINTER / WATER / SERVICE / POWER / SELF_SERVICE */
    private String type;

    private Double x;

    private Double y;

    /** AVAILABLE / MAINTENANCE */
    private String status;
}
