package com.casfms.calc;

import static com.casfms.calc.CalcFixtures.AIRCRAFT;
import static com.casfms.calc.CalcFixtures.LEGS;
import static com.casfms.calc.CalcFixtures.LOADS;
import static com.casfms.calc.LegPhase.OUTBOUND;
import static com.casfms.calc.LegPhase.RETURN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class MissionCalculatorTest {

    private static final double TOLERANCE = 0.01;

    private final MissionCalculator calculator = new MissionCalculator();

    @Test
    @Tag("REQ-CALC-01")
    @Tag("REQ-CALC-02")
    @Tag("REQ-CALC-03")
    @Tag("REQ-CALC-04")
    @Tag("REQ-CALC-05")
    @Tag("REQ-CALC-06")
    @Tag("REQ-CALC-07")
    @Tag("REQ-CALC-08")
    @Tag("REQ-CALC-09")
    @Tag("REQ-CALC-10")
    @Tag("REQ-CALC-11")
    @DisplayName("REQ-CALC-01..11: Referans senaryo")
    void referenceScenario() {
        CalculationResult result = calculator.calculate(CalcFixtures.reference());

        // REQ-CALC-01: 6 + 6 + 4 = 16
        assertEquals(16, result.totalDragIndex(), TOLERANCE);
        // REQ-CALC-02: 19000 + (500 + 500 + 450) + 7000 = 27450
        assertEquals(27450, result.grossWeightLb(), TOLERANCE);
        // REQ-CALC-03: 3000 × (1 + 16 × 0,005) = 3240
        assertEquals(3240, result.fuelFlowLbPerHr(), TOLERANCE);
        // REQ-CALC-05: 450 − 50 = 400
        assertEquals(400, result.groundSpeedKt(), TOLERANCE);
        // Bacak toplamı: 120 + 40 + 160 = 320
        assertEquals(320, result.routeLengthNm(), TOLERANCE);
        // REQ-CALC-06: 320 / 400 × 3240 + 15 / 60 × 3240 = 2592 + 810 = 3402
        assertEquals(3402, result.tripFuelLb(), TOLERANCE);
        // REQ-CALC-07: maks(3402 × 0,10 = 340,2 ; 800) = 800
        assertEquals(800, result.reserveFuelLb(), TOLERANCE);
        // REQ-CALC-08: 3402 + 800 = 4202
        assertEquals(4202, result.requiredFuelLb(), TOLERANCE);
        // REQ-CALC-09: 160 / 400 × 3240 + 800 = 1296 + 800 = 2096
        assertEquals(2096, result.bingoFuelLb(), TOLERANCE);
        // REQ-CALC-10: 2096 + 1000 = 3096
        assertEquals(3096, result.jokerFuelLb(), TOLERANCE);
        // REQ-CALC-11: 4202 ≤ 7000, 27450 ≤ 42000, yükler sınır içinde, rota var, yer hızı > 0
        assertTrue(result.feasible());
        assertTrue(result.reasons().isEmpty());
    }

    // --- REQ-CALC-11 karar sınırları ---

    /*
     * Yakıt sınırı için kayan noktada tam temsil edilen değerler:
     * DI 0 → akış 3000; rüzgâr 50 → yer hızı 450 − 50 = 400
     * sefer = 100 / 400 × 3000 + 100 / 400 × 3000 = 750 + 750 = 1500
     * rezerv = maks(150 ; 800) = 800 → gerekli = 2300
     */
    private CalculationResult calculateWithInternalFuel(double internalFuelLb) {
        AircraftPerformance aircraft = new AircraftPerformance(19000, 42000, internalFuelLb, 3000, 450);
        List<Leg> legs = List.of(new Leg(100, OUTBOUND), new Leg(100, RETURN));
        return calculator.calculate(new CalculationInput(aircraft, List.of(), legs, 0, 50, true));
    }

    @Test
    @Tag("REQ-CALC-11")
    @DisplayName("REQ-CALC-11: Gerekli yakıt = iç yakıt → UYGUN")
    void requiredFuelEqualToInternalFuelPasses() {
        CalculationResult result = calculateWithInternalFuel(2300);

        assertEquals(2300, result.requiredFuelLb(), TOLERANCE);
        assertTrue(result.feasible());
    }

    @Test
    @Tag("REQ-CALC-11")
    @DisplayName("REQ-CALC-11: Gerekli yakıt = iç yakıt + 1 → FUEL_INSUFFICIENT")
    void requiredFuelOneAboveInternalFuelFails() {
        // gerekli 2300 = iç yakıt 2299 + 1
        CalculationResult result = calculateWithInternalFuel(2299);

        assertEquals(List.of(FeasibilityReason.FUEL_INSUFFICIENT), result.reasons());
        assertFalse(result.feasible());
    }

    private CalculationResult calculateWithMtow(double mtowLb) {
        AircraftPerformance aircraft = new AircraftPerformance(19000, mtowLb, 7000, 3000, 450);
        return calculator.calculate(new CalculationInput(aircraft, LOADS, LEGS, 15, 50, true));
    }

    @Test
    @Tag("REQ-CALC-11")
    @DisplayName("REQ-CALC-11: Brüt ağırlık = MTOW → UYGUN")
    void grossWeightEqualToMtowPasses() {
        // brüt = 19000 + 1450 + 7000 = 27450 = MTOW
        assertTrue(calculateWithMtow(27450).feasible());
    }

    @Test
    @Tag("REQ-CALC-11")
    @DisplayName("REQ-CALC-11: Brüt ağırlık = MTOW + 1 → OVERWEIGHT")
    void grossWeightOneAboveMtowFails() {
        // brüt 27450 = MTOW 27449 + 1
        assertEquals(List.of(FeasibilityReason.OVERWEIGHT), calculateWithMtow(27449).reasons());
    }

    private CalculationResult calculateWithStationLoad(double loadWeightLb) {
        List<StationLoad> loads = List.of(new StationLoad(1, 500, loadWeightLb, 6, true));
        return calculator.calculate(new CalculationInput(AIRCRAFT, loads, LEGS, 15, 50, true));
    }

    @Test
    @Tag("REQ-CALC-11")
    @DisplayName("REQ-CALC-11: İstasyon yükü = azami yük → UYGUN")
    void stationLoadEqualToMaximumPasses() {
        assertTrue(calculateWithStationLoad(500).feasible());
    }

    @Test
    @Tag("REQ-CALC-11")
    @DisplayName("REQ-CALC-11: İstasyon yükü = azami yük + 1 → STATION_OVERLOAD")
    void stationLoadOneAboveMaximumFails() {
        assertEquals(List.of(FeasibilityReason.STATION_OVERLOAD), calculateWithStationLoad(501).reasons());
    }

    private CalculationResult calculateWithWind(double windKt) {
        return calculator.calculate(new CalculationInput(AIRCRAFT, LOADS, LEGS, 15, windKt, true));
    }

    @Test
    @Tag("REQ-CALC-05")
    @Tag("REQ-CALC-11")
    @DisplayName("REQ-CALC-11: Rüzgâr = seyir hızı → WIND_LIMIT, yakıt alanları boş")
    void windEqualToCruiseSpeedFails() {
        // yer hızı = 450 − 450 = 0
        CalculationResult result = calculateWithWind(450);

        assertFalse(result.feasible());
        assertEquals(List.of(FeasibilityReason.WIND_LIMIT), result.reasons());
        assertNull(result.tripFuelLb());
        assertNull(result.reserveFuelLb());
        assertNull(result.requiredFuelLb());
        assertNull(result.bingoFuelLb());
        assertNull(result.jokerFuelLb());
    }

    @Test
    @Tag("REQ-CALC-05")
    @Tag("REQ-CALC-11")
    @DisplayName("REQ-CALC-11: Rüzgâr = seyir hızı − 1 → WIND_LIMIT yok")
    void windOneBelowCruiseSpeedHasNoWindLimit() {
        // yer hızı = 450 − 449 = 1 > 0 (yakıt yetmez, ama rüzgâr gerekçesi yoktur)
        CalculationResult result = calculateWithWind(449);

        assertFalse(result.reasons().contains(FeasibilityReason.WIND_LIMIT));
    }

    // --- Geçersiz girdiler ---

    private void assertRejected(List<Leg> legs, double loiterMinutes, double windKt) {
        CalculationInput input = new CalculationInput(AIRCRAFT, LOADS, legs, loiterMinutes, windKt, true);

        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(input));
    }

    @Test
    @Tag("REQ-CALC-06")
    @DisplayName("REQ-CALC-06: Boş bacak listesi reddedilir")
    void emptyLegListIsRejected() {
        assertRejected(List.of(), 15, 50);
    }

    @Test
    @Tag("REQ-CALC-09")
    @DisplayName("REQ-CALC-09: Dönüş bacağı olmayan rota reddedilir")
    void routeWithoutReturnLegIsRejected() {
        assertRejected(List.of(new Leg(120, OUTBOUND)), 15, 50);
    }

    @Test
    @Tag("REQ-CALC-06")
    @DisplayName("REQ-CALC-06: Negatif bacak mesafesi reddedilir")
    void negativeDistanceIsRejected() {
        assertRejected(List.of(new Leg(-1, RETURN)), 15, 50);
    }

    @Test
    @Tag("REQ-CALC-06")
    @DisplayName("REQ-CALC-06: Negatif bekleme süresi reddedilir")
    void negativeLoiterIsRejected() {
        assertRejected(LEGS, -1, 50);
    }

    @Test
    @Tag("REQ-CALC-05")
    @DisplayName("REQ-CALC-05: Negatif rüzgâr hızı reddedilir")
    void negativeWindIsRejected() {
        assertRejected(LEGS, 15, -1);
    }
}
