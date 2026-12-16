package com.casfms.dto;

import java.util.List;

/** Planlamacı için uçak tipi: performans değerleri + istasyonlar + her istasyonun uyumlu mühimmatları. */
public record AircraftTypeDetailResponse(AircraftTypeResponse aircraftType, List<Station> hardpoints) {

    public record Station(HardpointResponse hardpoint, List<MunitionResponse> compatibleMunitions) {
    }
}
