package com.casfms.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.LoadoutRequest;
import com.casfms.dto.MissionDetailResponse;
import com.casfms.dto.MissionRequest;
import com.casfms.dto.MissionSummaryResponse;
import com.casfms.dto.ThreatSitesRequest;
import com.casfms.dto.WaypointsRequest;
import com.casfms.service.MissionLoadoutService;
import com.casfms.service.MissionMapService;
import com.casfms.service.MissionService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Planlamacının görevleri (REQ-MSN-01..06). Kimlik doğrulama ve sahiplik servislerde kontrol edilir;
 * bu sınıf yalnızca isteği servise aktarır.
 */
@RestController
@RequestMapping("/api/planner/missions")
@Tag(name = "Görev Planlama")
@RequiredArgsConstructor
public class MissionController {

    private final MissionService missionService;
    private final MissionLoadoutService loadoutService;
    private final MissionMapService mapService;

    @GetMapping
    public List<MissionSummaryResponse> list(Authentication authentication) {
        return missionService.list(authentication.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MissionDetailResponse create(@Valid @RequestBody MissionRequest request, Authentication authentication) {
        return missionService.create(request, authentication.getName());
    }

    @GetMapping("/{id}")
    public MissionDetailResponse get(@PathVariable Long id, Authentication authentication) {
        return missionService.get(id, authentication.getName());
    }

    @PutMapping("/{id}")
    public MissionDetailResponse update(@PathVariable Long id, @Valid @RequestBody MissionRequest request,
                                        Authentication authentication) {
        return missionService.update(id, request, authentication.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication authentication) {
        missionService.delete(id, authentication.getName());
    }

    @PutMapping("/{id}/loadout")
    public MissionDetailResponse replaceLoadout(@PathVariable Long id, @Valid @RequestBody LoadoutRequest request,
                                                Authentication authentication) {
        return loadoutService.replace(id, request.items(), authentication.getName());
    }

    @PutMapping("/{id}/waypoints")
    public MissionDetailResponse replaceWaypoints(@PathVariable Long id, @Valid @RequestBody WaypointsRequest request,
                                                  Authentication authentication) {
        return mapService.replaceWaypoints(id, request.points(), authentication.getName());
    }

    @PutMapping("/{id}/threat-sites")
    public MissionDetailResponse replaceThreatSites(@PathVariable Long id, @Valid @RequestBody ThreatSitesRequest request,
                                                    Authentication authentication) {
        return mapService.replaceThreatSites(id, request.sites(), authentication.getName());
    }
}
