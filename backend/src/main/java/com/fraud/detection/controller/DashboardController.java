package com.fraud.detection.controller;

import com.fraud.detection.dto.dashboard.DashboardSummaryDto;
import com.fraud.detection.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public DashboardSummaryDto summary() {
        return dashboardService.summary();
    }

    @GetMapping("/risk-distribution")
    public Map<String, Integer> riskDistribution() {
        return dashboardService.riskDistribution();
    }
}
