package com.casfms.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.AirBaseResponse;
import com.casfms.dto.AircraftResponse;
import com.casfms.dto.AircraftTypeDetailResponse;
import com.casfms.dto.MunitionResponse;
import com.casfms.dto.PilotResponse;
import com.casfms.dto.ThreatTypeResponse;
import com.casfms.service.AirBaseService;
import com.casfms.service.AircraftService;
import com.casfms.service.CatalogService;
import com.casfms.service.MunitionService;
import com.casfms.service.ThreatTypeService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/** Salt-okunur seçim listeleri; giriş yapmış her rol erişir. */
@RestController
@RequestMapping("/api/catalog")
@Tag(name = "Katalog")
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalogService;
    private final AircraftService aircraftService;
    private final MunitionService munitionService;
    private final ThreatTypeService threatTypeService;
    private final AirBaseService airBaseService;

    @GetMapping("/aircraft")
    public List<AircraftResponse> aircraft() {
        return aircraftService.list();
    }

    @GetMapping("/aircraft-types/{id}")
    public AircraftTypeDetailResponse aircraftType(@PathVariable Long id) {
        return catalogService.aircraftType(id);
    }

    @GetMapping("/munitions")
    public List<MunitionResponse> munitions() {
        return munitionService.list();
    }

    @GetMapping("/threat-types")
    public List<ThreatTypeResponse> threatTypes() {
        return threatTypeService.list();
    }

    @GetMapping("/air-bases")
    public List<AirBaseResponse> airBases() {
        return airBaseService.list();
    }

    @GetMapping("/pilots")
    public List<PilotResponse> pilots() {
        return catalogService.activePilots();
    }
}
