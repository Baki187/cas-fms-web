package com.casfms.calc;

import static com.casfms.calc.LegPhase.OUTBOUND;
import static com.casfms.calc.LegPhase.RETURN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * REQ-CALC-11 daraltılmış karar tablosu (E: koşul sağlanıyor, H: sağlanmıyor, -: önemsiz).
 *
 * <pre>
 * | Kural | Yakıt | Ağırlık | İstasyon | Rota | Rüzgâr | Sonuç                                       |
 * |-------|-------|---------|----------|------|--------|---------------------------------------------|
 * | R1    |   E   |    E    |    E     |  E   |   E    | UYGUN, gerekçe yok                          |
 * | R2    |   H   |    -    |    -     |  -   |   E    | UYGUN DEĞİL, FUEL_INSUFFICIENT              |
 * | R3    |   -   |    H    |    -     |  -   |   -    | UYGUN DEĞİL, OVERWEIGHT                     |
 * | R4    |   -   |    -    |    H     |  -   |   -    | UYGUN DEĞİL, STATION_OVERLOAD/INCOMPATIBLE  |
 * | R5    |   -   |    -    |    -     |  H   |   -    | UYGUN DEĞİL, ROUTE_NOT_FOUND                |
 * | R6    |   -   |    -    |    -     |  -   |   H    | UYGUN DEĞİL, WIND_LIMIT                     |
 * </pre>
 *
 * "-" olan koşullarda referans senaryonun geçen değerleri kullanılır. R4 iki satırla
 * (aşırı yük, uyumsuz yük) sınanır.
 */
@Tag("REQ-CALC-11")
class FeasibilityDecisionTableTest {

    private static final boolean PASS = true;
    private static final boolean FAIL = false;

    private enum Station { OK, OVERLOADED, INCOMPATIBLE }

    private final MissionCalculator calculator = new MissionCalculator();

    static Stream<Arguments> rules() {
        return Stream.of(
                Arguments.of("R1", PASS, PASS, Station.OK, PASS, PASS, null),
                Arguments.of("R2", FAIL, PASS, Station.OK, PASS, PASS, FeasibilityReason.FUEL_INSUFFICIENT),
                Arguments.of("R3", PASS, FAIL, Station.OK, PASS, PASS, FeasibilityReason.OVERWEIGHT),
                Arguments.of("R4", PASS, PASS, Station.OVERLOADED, PASS, PASS, FeasibilityReason.STATION_OVERLOAD),
                Arguments.of("R4", PASS, PASS, Station.INCOMPATIBLE, PASS, PASS, FeasibilityReason.STATION_INCOMPATIBLE),
                Arguments.of("R5", PASS, PASS, Station.OK, FAIL, PASS, FeasibilityReason.ROUTE_NOT_FOUND),
                Arguments.of("R6", PASS, PASS, Station.OK, PASS, FAIL, FeasibilityReason.WIND_LIMIT));
    }

    @DisplayName("REQ-CALC-11: Karar tablosu")
    @ParameterizedTest(name = "REQ-CALC-11 {0}: yakıt={1}, ağırlık={2}, istasyon={3}, rota={4}, rüzgâr={5} → {6}")
    @MethodSource("rules")
    void decisionTable(String rule, boolean fuel, boolean weight, Station station,
                       boolean route, boolean wind, FeasibilityReason expected) {
        CalculationResult result = calculator.calculate(input(fuel, weight, station, route, wind));

        if (expected == null) {
            assertTrue(result.feasible());
            assertTrue(result.reasons().isEmpty());
        } else {
            assertFalse(result.feasible());
            assertTrue(result.reasons().contains(expected), () -> "Gerekçeler: " + result.reasons());
        }
    }

    @Test
    @DisplayName("REQ-CALC-11: Yakıt ve ağırlık birlikte kalırsa iki gerekçe de listelenir")
    void allFailedChecksAreListed() {
        CalculationResult result = calculator.calculate(input(FAIL, FAIL, Station.OK, PASS, PASS));

        assertEquals(List.of(FeasibilityReason.FUEL_INSUFFICIENT, FeasibilityReason.OVERWEIGHT),
                result.reasons());
    }

    /** Referans senaryodan yola çıkar, yalnızca "H" olan koşulları bozar. */
    private CalculationInput input(boolean fuel, boolean weight, Station station, boolean route, boolean wind) {
        // Ağırlık H: MTOW 27000 < brüt 27450
        AircraftPerformance aircraft = new AircraftPerformance(19000, weight ? 42000 : 27000, 7000, 3000, 450);

        // İstasyon H: 3. istasyonun azami yükü 400 < 450 lb, ya da yük uyumsuz (ağırlık ve DI aynı kalır)
        List<StationLoad> loads = List.of(
                CalcFixtures.LOADS.get(0),
                CalcFixtures.LOADS.get(1),
                new StationLoad(3, station == Station.OVERLOADED ? 400 : 2000, 450, 4,
                        station != Station.INCOMPATIBLE));

        // Yakıt H: dönüş 800 NM → sefer = 960 / 400 × 3240 + 810 = 8586 > 7000
        List<Leg> legs = fuel
                ? CalcFixtures.LEGS
                : List.of(new Leg(120, OUTBOUND), new Leg(40, OUTBOUND), new Leg(800, RETURN));

        // Rüzgâr H: rüzgâr 450 = seyir hızı → yer hızı 0
        double windKt = wind ? CalcFixtures.WIND_KT : 450;

        return new CalculationInput(aircraft, loads, legs, CalcFixtures.LOITER_MINUTES, windKt, route);
    }
}
