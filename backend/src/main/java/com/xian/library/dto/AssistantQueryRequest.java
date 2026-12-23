package com.xian.library.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AssistantQueryRequest {

    @NotBlank(message = "请输入要咨询的问题")
    private String text;
}
