package com.xian.library.controller;

import com.xian.library.common.Result;
import com.xian.library.dto.AssistantQueryRequest;
import com.xian.library.service.AssistantService;
import com.xian.library.vo.AssistantVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final AssistantService assistantService;

    public AssistantController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping("/query")
    public Result<AssistantVO> query(@Valid @RequestBody AssistantQueryRequest request) {
        return Result.ok(assistantService.query(request));
    }
}
