package com.casfms.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Rol erişim testleri için basit uçlar (REQ-AUTH-03, REQ-AUTH-05).
 * Erişim kuralları SecurityConfig'te URL bazında tanımlıdır; burada iş mantığı yoktur.
 */
@RestController
@Tag(name = "Sistem")
public class RolePingController {

    @GetMapping("/api/super-admin/ping")
    public Map<String, String> superAdminPing() {
        return Map.of("pong", "SUPER_ADMIN");
    }

    @GetMapping("/api/admin/ping")
    public Map<String, String> adminPing() {
        return Map.of("pong", "ADMIN");
    }

    @GetMapping("/api/planner/ping")
    public Map<String, String> plannerPing() {
        return Map.of("pong", "PLANNER");
    }

    @GetMapping("/api/pilot/ping")
    public Map<String, String> pilotPing() {
        return Map.of("pong", "PILOT");
    }
}
