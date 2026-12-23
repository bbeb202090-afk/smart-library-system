package com.xian.library.controller;

import com.xian.library.common.Result;
import com.xian.library.dto.EventQuery;
import com.xian.library.dto.EventSaveRequest;
import com.xian.library.security.RequireRole;
import com.xian.library.service.EventService;
import com.xian.library.vo.EventVO;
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
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public Result<List<EventVO>> search(@ModelAttribute EventQuery query) {
        return Result.ok(eventService.search(query));
    }

    @GetMapping("/{id}")
    public Result<EventVO> get(@PathVariable Long id) {
        return Result.ok(eventService.get(id));
    }

    @PostMapping
    @RequireRole
    public Result<EventVO> create(@Valid @RequestBody EventSaveRequest request) {
        return Result.ok(eventService.create(request));
    }

    @PutMapping("/{id}")
    @RequireRole
    public Result<EventVO> update(@PathVariable Long id, @Valid @RequestBody EventSaveRequest request) {
        return Result.ok(eventService.update(id, request));
    }
}
