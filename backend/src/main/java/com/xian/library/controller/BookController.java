package com.xian.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xian.library.common.Result;
import com.xian.library.dto.BookQuery;
import com.xian.library.dto.BookSaveRequest;
import com.xian.library.security.RequireRole;
import com.xian.library.service.BookService;
import com.xian.library.vo.BookVO;
import com.xian.library.vo.CopyVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping
    public Result<Page<BookVO>> search(@ModelAttribute BookQuery query) {
        return Result.ok(bookService.search(query));
    }

    @GetMapping("/{id}")
    public Result<BookVO> detail(@PathVariable Long id) {
        return Result.ok(bookService.detail(id));
    }

    @GetMapping("/{id}/copies")
    public Result<List<CopyVO>> copies(@PathVariable Long id) {
        return Result.ok(bookService.copies(id));
    }

    @PostMapping
    @RequireRole
    public Result<BookVO> create(@Valid @RequestBody BookSaveRequest request) {
        return Result.ok(bookService.create(request));
    }

    @PutMapping("/{id}")
    @RequireRole
    public Result<BookVO> update(@PathVariable Long id, @Valid @RequestBody BookSaveRequest request) {
        return Result.ok(bookService.update(id, request));
    }
}
