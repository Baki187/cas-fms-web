package com.casfms.dto;

import com.casfms.domain.AircraftCategory;
import com.casfms.domain.AircraftType;

public record AircraftTypeResponse(Long id, String name, AircraftCategory category, double emptyWeightLb,
                                   double mtowLb, double internalFuelLb, double baseFuelFlowLbPerHr,
                                   double cruiseSpeedKt, String modelFile) {

    public static AircraftTypeResponse from(AircraftType t) {
        return new AircraftTypeResponse(t.getId(), t.getName(), t.getCategory(), t.getEmptyWeightLb(),
            t.getMtowLb(), t.getInternalFuelLb(), t.getBaseFuelFlowLbPerHr(), t.getCruiseSpeedKt(),
            t.getModelFile());
    }
}
