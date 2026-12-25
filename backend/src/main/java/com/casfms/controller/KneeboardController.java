package com.casfms.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.KneeboardResponse;
import com.casfms.service.KneeboardService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/** Pilotun uçuş kartları listesi (REQ-KNEE-02). PDF: GET /api/pilot/missions/{id}/kneeboard.pdf */
@RestController
@RequestMapping("/api/pilot/kneeboards")
@Tag(name = "Pilot")
@RequiredArgsConstructor
public class KneeboardController {

    private final KneeboardService kneeboardService;

    @GetMapping
    public List<KneeboardResponse> list(Authentication authentication) {
        return kneeboardService.list(authentication.getName());
    }
}
