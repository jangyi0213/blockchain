package com.example.gradecert.controller;

import com.example.gradecert.common.ApiResponse;
import com.example.gradecert.dto.SystemDtos.SystemOverview;
import com.example.gradecert.service.SystemOverviewService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system")
public class SystemController {
    private final SystemOverviewService systemOverviewService;

    public SystemController(SystemOverviewService systemOverviewService) {
        this.systemOverviewService = systemOverviewService;
    }

    @GetMapping("/overview")
    public ApiResponse<SystemOverview> overview() {
        return ApiResponse.ok(systemOverviewService.overview());
    }
}
