package com.xian.library.controller;

import com.xian.library.common.Result;
import com.xian.library.dto.AreaUpdateRequest;
import com.xian.library.security.RequireRole;
import com.xian.library.security.UserContext;
import com.xian.library.service.GuideService;
import com.xian.library.vo.FloorGuideVO;
import com.xian.library.vo.FloorVO;
import com.xian.library.vo.PlaceVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class GuideController {

    private final GuideService guideService;

    public GuideController(GuideService guideService) {
        this.guideService = guideService;
    }

    @GetMapping("/floors")
    public Result<List<FloorVO>> floors() {
        return Result.ok(guideService.floors());
    }

    @GetMapping("/floors/{id}/guide")
    public Result<FloorGuideVO> guide(@PathVariable Long id) {
        return Result.ok(guideService.guide(id, UserContext.require().role()));
    }

    @GetMapping("/places")
    public Result<List<PlaceVO>> places(@RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) Long floorId) {
        return Result.ok(guideService.places(keyword, floorId));
    }

    @GetMapping("/areas")
    public Result<List<PlaceVO>> areas() {
        return Result.ok(guideService.areaOptions());
    }

    @PutMapping("/areas/{id}")
    @RequireRole
    public Result<PlaceVO> updateArea(@PathVariable Long id, @RequestBody AreaUpdateRequest request) {
        return Result.ok(guideService.updateArea(id, request));
    }
}
