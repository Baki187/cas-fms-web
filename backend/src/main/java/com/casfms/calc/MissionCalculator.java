package com.casfms.calc;

import java.util.ArrayList;
import java.util.List;

/** REQ-CALC-01..11: yakıt hesabı ve uygunluk kararı. */
public class MissionCalculator {

    /**
     * @throws IllegalArgumentException bacak listesi boşsa, dönüş bacağı yoksa veya
     *                                  mesafe, bekleme süresi ya da rüzgâr negatifse
     */
    public CalculationResult calculate(CalculationInput input) {
        validate(input);

        AircraftPerformance aircraft = input.aircraft();
        double totalDragIndex = FuelFormulas.totalDragIndex(input.loads());
        double grossWeight = FuelFormulas.grossWeight(
                aircraft.emptyWeightLb(), input.loads(), aircraft.internalFuelLb());
        double fuelFlow = FuelFormulas.fuelFlow(aircraft.baseFuelFlowLbPerHr(), totalDragIndex);
        double groundSpeed = FuelFormulas.groundSpeed(aircraft.cruiseSpeedKt(), input.windSpeedKt());
        double routeLength = input.legs().stream().mapToDouble(Leg::distanceNm).sum();

        Double tripFuel = null;
        Double reserveFuel = null;
        Double requiredFuel = null;
        Double bingoFuel = null;
        Double jokerFuel = null;
        if (groundSpeed > 0) {
            double legsFuel = 0;
            double returnFuel = 0;
            for (Leg leg : input.legs()) {
                double fuel = FuelFormulas.legFuel(leg.distanceNm(), groundSpeed, fuelFlow);
                legsFuel += fuel;
                if (leg.phase() == LegPhase.RETURN) {
                    returnFuel += fuel;
                }
            }
            tripFuel = legsFuel + FuelFormulas.loiterFuel(input.loiterMinutes(), fuelFlow);
            reserveFuel = FuelFormulas.reserveFuel(tripFuel);
            requiredFuel = tripFuel + reserveFuel;
            bingoFuel = FuelFormulas.bingoFuel(returnFuel, reserveFuel);
            jokerFuel = FuelFormulas.jokerFuel(bingoFuel);
        }

        List<FeasibilityReason> reasons = evaluate(input, grossWeight, groundSpeed, requiredFuel);

        return new CalculationResult(totalDragIndex, grossWeight, fuelFlow, groundSpeed, routeLength,
                tripFuel, reserveFuel, requiredFuel, bingoFuel, jokerFuel,
                reasons.isEmpty(), reasons);
    }

    /** REQ-CALC-11: tüm kontroller değerlendirilir; kalan her biri listeye girer. */
    private List<FeasibilityReason> evaluate(CalculationInput input, double grossWeight,
                                             double groundSpeed, Double requiredFuel) {
        List<FeasibilityReason> reasons = new ArrayList<>();
        if (requiredFuel != null && requiredFuel > input.aircraft().internalFuelLb()) {
            reasons.add(FeasibilityReason.FUEL_INSUFFICIENT);
        }
        if (grossWeight > input.aircraft().mtowLb()) {
            reasons.add(FeasibilityReason.OVERWEIGHT);
        }
        if (input.loads().stream().anyMatch(load -> load.loadWeightLb() > load.maxLoadLb())) {
            reasons.add(FeasibilityReason.STATION_OVERLOAD);
        }
        if (input.loads().stream().anyMatch(load -> !load.compatible())) {
            reasons.add(FeasibilityReason.STATION_INCOMPATIBLE);
        }
        if (!input.routeFound()) {
            reasons.add(FeasibilityReason.ROUTE_NOT_FOUND);
        }
        if (groundSpeed <= 0) {
            reasons.add(FeasibilityReason.WIND_LIMIT);
        }
        return List.copyOf(reasons);
    }

    private void validate(CalculationInput input) {
        if (input.legs() == null || input.legs().isEmpty()) {
            throw new IllegalArgumentException("Rotada en az bir bacak olmalıdır");
        }
        if (input.legs().stream().noneMatch(leg -> leg.phase() == LegPhase.RETURN)) {
            throw new IllegalArgumentException("Rotada en az bir dönüş bacağı olmalıdır");
        }
        if (input.legs().stream().anyMatch(leg -> leg.distanceNm() < 0)) {
            throw new IllegalArgumentException("Bacak mesafesi negatif olamaz");
        }
        if (input.loiterMinutes() < 0) {
            throw new IllegalArgumentException("Bekleme süresi negatif olamaz");
        }
        if (input.windSpeedKt() < 0) {
            throw new IllegalArgumentException("Rüzgâr hızı negatif olamaz");
        }
    }
}
