package com.xian.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("floor")
public class Floor {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String mapPath;
}
