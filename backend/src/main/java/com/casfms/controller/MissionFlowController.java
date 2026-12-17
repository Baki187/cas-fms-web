package com.casfms.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.MissionDetailResponse;
import com.casfms.dto.ReviewResponse;
import com.casfms.service.MissionFlowService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/** Planlamacının akış işlemleri (REQ-FLOW-01, REQ-NOTIF-01). Sahiplik ve koşullar serviste denetlenir. */
@RestController
@RequestMapping("/api/planner/missions/{id}")
@Tag(name = "Onay Akışı")
@RequiredArgsConstructor
public class MissionFlowController {

    private final MissionFlowService flowService;

    @PostMapping("/submit")
    public MissionDetailResponse submit(@PathVariable Long id, Authentication authentication) {
        return flowService.submit(id, authentication.getName());
    }

    @GetMapping("/reviews")
    public List<ReviewResponse> reviews(@PathVariable Long id, Authentication authentication) {
        return flowService.plannerReviews(id, authentication.getName());
    }
}
