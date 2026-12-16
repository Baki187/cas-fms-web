package com.casfms.calc;

/** Uçak tipinin hesapta kullanılan performans verisi. */
public record AircraftPerformance(
        double emptyWeightLb,
        double mtowLb,
        double internalFuelLb,
        double baseFuelFlowLbPerHr,
        double cruiseSpeedKt) {
}
