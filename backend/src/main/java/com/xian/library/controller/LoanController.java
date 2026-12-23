package com.xian.library.controller;

import com.xian.library.common.Result;
import com.xian.library.dto.LoanCreateRequest;
import com.xian.library.security.RequireRole;
import com.xian.library.security.UserContext;
import com.xian.library.service.LoanService;
import com.xian.library.vo.LoanVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @GetMapping("/me/loans")
    public Result<List<LoanVO>> myLoans() {
        return Result.ok(loanService.listByReader(UserContext.require().id()));
    }

    @GetMapping("/loans")
    @RequireRole
    public Result<List<LoanVO>> allLoans(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return Result.ok(loanService.listAll(activeOnly));
    }

    @PostMapping("/loans")
    @RequireRole
    public Result<LoanVO> borrow(@Valid @RequestBody LoanCreateRequest request) {
        return Result.ok(loanService.borrow(request));
    }

    @PostMapping("/loans/{id}/return")
    @RequireRole
    public Result<LoanVO> returnLoan(@PathVariable Long id) {
        return Result.ok(loanService.returnLoan(id));
    }
}
