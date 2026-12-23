package com.xian.library.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EventSaveRequest {

    @NotNull(message = "请选择举办区域")
    private Long areaId;

    @NotBlank(message = "活动标题不能为空")
    private String title;

    private String description;

    @NotNull(message = "请选择开始时间")
    private LocalDateTime startsAt;

    @NotNull(message = "请选择结束时间")
    private LocalDateTime endsAt;

    /** PUBLISHED / DRAFT / CANCELLED */
    private String status;
}
