package com.casfms.calc;

import java.util.List;

/** Hesaplama girdisi. {@code routeFound}: tehditlerden kaçınan rota bulunabildi mi (REQ-ROUTE). */
public record CalculationInput(
        AircraftPerformance aircraft,
        List<StationLoad> loads,
        List<Leg> legs,
        double loiterMinutes,
        double windSpeedKt,
        boolean routeFound) {
}
