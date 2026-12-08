package com.zmy.classbuddy.controller;

import com.zmy.classbuddy.common.ApiResponse;
import com.zmy.classbuddy.dto.DashboardDtos;
import com.zmy.classbuddy.security.AuthUser;
import com.zmy.classbuddy.security.CurrentUser;
import com.zmy.classbuddy.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ApiResponse<DashboardDtos.DashboardResponse> get(@CurrentUser AuthUser user,
                                   @RequestParam(required = false) Long classId) {
        return ApiResponse.ok(dashboardService.get(user, classId));
    }
}
