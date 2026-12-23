package com.xian.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("area")
public class Area {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long floorId;

    private String name;

    /** READING_ROOM / CORRIDOR / SEMINAR / SERVICE / PRINT / EXHIBITION */
    private String kind;

    /** JSON 数组：[[x,y], ...]，坐标为 0~1 的相对值 */
    private String polygon;

    /** OPEN / CLOSED */
    private String status;
}
