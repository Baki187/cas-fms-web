package com.casfms.calc;

import java.util.List;

/**
 * gereksinimler.md Bölüm 4 formülleri. Birimler: ağırlık/yakıt lb, mesafe NM, hız knot.
 * Yuvarlama yapılmaz.
 */
public final class FuelFormulas {

    private FuelFormulas() {
    }

    /** REQ-CALC-01 */
    public static double totalDragIndex(List<StationLoad> loads) {
        return loads.stream().mapToDouble(StationLoad::dragIndex).sum();
    }

    /** REQ-CALC-02: tam yakıt varsayılır. */
    public static double grossWeight(double emptyWeightLb, List<StationLoad> loads, double internalFuelLb) {
        return emptyWeightLb + loads.stream().mapToDouble(StationLoad::loadWeightLb).sum() + internalFuelLb;
    }

    /** REQ-CALC-03 */
    public static double fuelFlow(double baseFuelFlowLbPerHr, double totalDragIndex) {
        return baseFuelFlowLbPerHr * (1 + totalDragIndex * CalcConstants.DRAG_FACTOR);
    }

    /** REQ-CALC-05: tüm bacaklarda karşıdan rüzgâr. */
    public static double groundSpeed(double cruiseSpeedKt, double windSpeedKt) {
        return cruiseSpeedKt - windSpeedKt;
    }

    /** REQ-CALC-06: tek bacağın yakıtı. Yer hızı pozitif olmalıdır. */
    public static double legFuel(double distanceNm, double groundSpeedKt, double fuelFlowLbPerHr) {
        return distanceNm / groundSpeedKt * fuelFlowLbPerHr;
    }

    /** REQ-CALC-06: hedef üzerinde bekleme yakıtı. */
    public static double loiterFuel(double loiterMinutes, double fuelFlowLbPerHr) {
        return loiterMinutes / 60 * fuelFlowLbPerHr;
    }

    /** REQ-CALC-07 */
    public static double reserveFuel(double tripFuelLb) {
        return Math.max(tripFuelLb * CalcConstants.RESERVE_RATIO, CalcConstants.MIN_RESERVE_LB);
    }

    /** REQ-CALC-09 */
    public static double bingoFuel(double returnFuelLb, double reserveFuelLb) {
        return returnFuelLb + reserveFuelLb;
    }

    /** REQ-CALC-10 */
    public static double jokerFuel(double bingoFuelLb) {
        return bingoFuelLb + CalcConstants.JOKER_MARGIN_LB;
    }
}
