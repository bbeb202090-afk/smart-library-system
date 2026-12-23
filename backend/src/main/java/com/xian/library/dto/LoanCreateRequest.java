package com.xian.library.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoanCreateRequest {

    @NotBlank(message = "请输入读者号")
    private String readerNo;

    @NotBlank(message = "请输入图书条码")
    private String barcode;

    /** 可选，默认取 app.loan.days */
    private Integer days;
}
