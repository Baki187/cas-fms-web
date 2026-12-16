package com.casfms.dto;

import com.casfms.domain.AirBase;

public record AirBaseResponse(Long id, String name, String icaoCode, double latitude, double longitude) {

    public static AirBaseResponse from(AirBase b) {
        return new AirBaseResponse(b.getId(), b.getName(), b.getIcaoCode(), b.getLatitude(), b.getLongitude());
    }
}
