package com.casfms.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.casfms.domain.FuelCalculation;

/** Hesap geçmişi satırı (REQ-CALC-12); rota çizimi içermez, ayrıntı için /calculations/latest. */
public record CalculationSummaryResponse(
    Long id,
    LocalDateTime calculatedAt,
    boolean feasible,
    List<CalculationResponse.Coded> reasons,
    Double routeLengthNm,
    Double requiredFuelLb,
    Double bingoFuelLb,
    Double jokerFuelLb,
    double windSpeedKt,
    boolean fallbackUsed
) {

    public static CalculationSummaryResponse from(FuelCalculation c) {
        return new CalculationSummaryResponse(c.getId(), c.getCalculatedAt(), c.isFeasible(),
            CalculationResponse.reasons(c.getReasons()), c.getRouteLengthNm(),
            c.getRequiredFuelLb(), c.getBingoFuelLb(), c.getJokerFuelLb(),
            c.getWeatherSnapshot().getWindSpeedKt(), c.getWeatherSnapshot().isFallbackUsed());
    }
}
