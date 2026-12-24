package com.casfms.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.AdminDashboardResponse;
import com.casfms.dto.PilotDashboardResponse;
import com.casfms.dto.PlannerDashboardResponse;
import com.casfms.dto.SuperAdminDashboardResponse;
import com.casfms.service.AdminDashboardService;
import com.casfms.service.MissionDashboardService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/** Rol panoları (REQ-DASH-01, REQ-DASH-02). Her pano yalnızca kendi rolüne açıktır; kurallar SecurityConfig'te. */
@RestController
@Tag(name = "Pano")
@RequiredArgsConstructor
public class DashboardController {

    private final AdminDashboardService adminDashboardService;
    private final MissionDashboardService missionDashboardService;

    @GetMapping("/api/super-admin/dashboard")
    public SuperAdminDashboardResponse superAdmin(Authentication authentication) {
        return adminDashboardService.superAdmin(authentication.getName());
    }

    @GetMapping("/api/admin/dashboard")
    public AdminDashboardResponse admin(Authentication authentication) {
        return adminDashboardService.admin(authentication.getName());
    }

    @GetMapping("/api/planner/dashboard")
    public PlannerDashboardResponse planner(Authentication authentication) {
        return missionDashboardService.planner(authentication.getName());
    }

    @GetMapping("/api/pilot/dashboard")
    public PilotDashboardResponse pilot(Authentication authentication) {
        return missionDashboardService.pilot(authentication.getName());
    }
}
