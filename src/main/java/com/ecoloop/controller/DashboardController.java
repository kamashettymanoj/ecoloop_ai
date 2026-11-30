package com.ecoloop.controller;

import com.ecoloop.dto.DashboardResponse;
import com.ecoloop.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Role-aware dashboard summary for the authenticated user. */
@Tag(name = "Dashboard")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "My dashboard summary (buyer/seller/admin aware)")
    @GetMapping("/me")
    public DashboardResponse me() {
        return dashboardService.forCurrentUser();
    }
}
