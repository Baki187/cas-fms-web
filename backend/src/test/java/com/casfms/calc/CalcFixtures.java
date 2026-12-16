package com.casfms.calc;

import static com.casfms.calc.LegPhase.OUTBOUND;
import static com.casfms.calc.LegPhase.RETURN;

import java.util.List;

/** Testlerin ortak referans senaryosu (beklenen değerleri elle hesaplanmıştır). */
final class CalcFixtures {

    static final AircraftPerformance AIRCRAFT = new AircraftPerformance(19000, 42000, 7000, 3000, 450);

    static final List<StationLoad> LOADS = List.of(
            new StationLoad(1, 2000, 500, 6, true),
            new StationLoad(2, 2000, 500, 6, true),
            new StationLoad(3, 2000, 450, 4, true));

    static final List<Leg> LEGS = List.of(
            new Leg(120, OUTBOUND),
            new Leg(40, OUTBOUND),
            new Leg(160, RETURN));

    static final double LOITER_MINUTES = 15;
    static final double WIND_KT = 50;

    static CalculationInput reference() {
        return new CalculationInput(AIRCRAFT, LOADS, LEGS, LOITER_MINUTES, WIND_KT, true);
    }

    private CalcFixtures() {
    }
}
