package com.xian.library.controller;

import com.xian.library.common.Result;
import com.xian.library.dto.CopySaveRequest;
import com.xian.library.security.RequireRole;
import com.xian.library.service.CopyService;
import com.xian.library.vo.CopyVO;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/copies")
@RequireRole
public class CopyController {

    private final CopyService copyService;

    public CopyController(CopyService copyService) {
        this.copyService = copyService;
    }

    @PostMapping
    public Result<CopyVO> create(@RequestBody CopySaveRequest request) {
        return Result.ok(copyService.create(request));
    }

    @PutMapping("/{id}")
    public Result<CopyVO> update(@PathVariable Long id, @RequestBody CopySaveRequest request) {
        return Result.ok(copyService.update(id, request));
    }
}
