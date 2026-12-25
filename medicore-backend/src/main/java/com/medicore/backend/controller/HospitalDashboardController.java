
package com.medicore.backend.controller;

import com.medicore.backend.dto.HospitalDashboardResponse;
import com.medicore.backend.service.HospitalDashboardService;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/hospitals")
public class HospitalDashboardController {

    private final HospitalDashboardService dashboardService;

    public HospitalDashboardController(
            HospitalDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/{hospitalId}/dashboard")
    public HospitalDashboardResponse getDashboard(
            @PathVariable Long hospitalId,
            @AuthenticationPrincipal Jwt jwt) {

        if (jwt == null || jwt.getClaim("userId") == null) {
            throw new AccessDeniedException(
                    "Authenticated user identity is missing");
        }

        Long userId = jwt.getClaim("userId");

        return dashboardService.getDashboard(
                userId,
                hospitalId);
    }
}
