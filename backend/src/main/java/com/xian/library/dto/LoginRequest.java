package com.xian.library.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "请输入读者号或馆员号")
    private String readerNo;

    @NotBlank(message = "请输入密码")
    private String password;
}
