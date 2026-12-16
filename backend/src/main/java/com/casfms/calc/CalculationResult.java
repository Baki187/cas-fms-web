package com.casfms.calc;

import java.util.List;

/**
 * Hesaplama sonucu. Yer hızı sıfır veya altındaysa yakıt hesaplanamaz ve
 * yakıt alanları {@code null} olur.
 */
public record CalculationResult(
        double totalDragIndex,
        double grossWeightLb,
        double fuelFlowLbPerHr,
        double groundSpeedKt,
        double routeLengthNm,
        Double tripFuelLb,
        Double reserveFuelLb,
        Double requiredFuelLb,
        Double bingoFuelLb,
        Double jokerFuelLb,
        boolean feasible,
        List<FeasibilityReason> reasons) {
}
