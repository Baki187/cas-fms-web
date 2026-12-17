package com.casfms.controller;

import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.MissionSummaryResponse;
import com.casfms.dto.PilotMissionDetailResponse;
import com.casfms.dto.ReviewRequest;
import com.casfms.dto.ReviewResponse;
import com.casfms.service.KneeboardService;
import com.casfms.service.MissionFlowService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Pilotun görevleri (REQ-FLOW-02, REQ-FLOW-03, REQ-KNEE-01). Rol URL kuralıyla, atama serviste denetlenir. */
@RestController
@RequestMapping("/api/pilot/missions")
@Tag(name = "Pilot")
@RequiredArgsConstructor
public class PilotMissionController {

    private final MissionFlowService flowService;
    private final KneeboardService kneeboardService;

    @GetMapping
    public List<MissionSummaryResponse> list(Authentication authentication) {
        return flowService.pilotList(authentication.getName());
    }

    @GetMapping("/{id}")
    public PilotMissionDetailResponse get(@PathVariable Long id, Authentication authentication) {
        return flowService.pilotGet(id, authentication.getName());
    }

    @PostMapping("/{id}/review")
    public ReviewResponse review(@PathVariable Long id, @Valid @RequestBody ReviewRequest request,
                                 Authentication authentication) {
        return flowService.review(id, request, authentication.getName());
    }

    @GetMapping("/{id}/kneeboard.pdf")
    public ResponseEntity<byte[]> kneeboard(@PathVariable Long id, Authentication authentication) {
        byte[] pdf = kneeboardService.kneeboard(id, authentication.getName());
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename("ucus-karti-" + id + ".pdf").build().toString())
            .body(pdf);
    }
}
