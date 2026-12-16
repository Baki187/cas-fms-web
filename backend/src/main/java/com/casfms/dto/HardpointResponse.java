package com.casfms.dto;

import com.casfms.domain.Hardpoint;

public record HardpointResponse(Long id, Long aircraftTypeId, int stationNo, double maxLoadLb,
                                double posX, double posY, double posZ) {

    public static HardpointResponse from(Hardpoint h) {
        return new HardpointResponse(h.getId(), h.getAircraftType().getId(), h.getStationNo(), h.getMaxLoadLb(),
            h.getPosX(), h.getPosY(), h.getPosZ());
    }
}
