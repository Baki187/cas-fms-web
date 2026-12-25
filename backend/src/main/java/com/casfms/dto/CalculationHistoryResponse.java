package com.casfms.dto;

import java.time.LocalDateTime;

import com.casfms.domain.FuelCalculation;

/**
 * Planlamacının tüm görevlerini kapsayan hesap geçmişinin satırı (REQ-CALC-14).
 * Gerekli yakıt, rota bulunamadıysa veya rüzgâr limiti aşıldıysa null.
 */
public record CalculationHistoryResponse(
    Long id,
    Long missionId,
    String missionName,
    LocalDateTime calculatedAt,
    boolean feasible,
    Double requiredFuelLb,
    Double routeLengthNm,
    boolean fallbackUsed
) {

    public static CalculationHistoryResponse from(FuelCalculation c) {
        return new CalculationHistoryResponse(c.getId(), c.getMission().getId(), c.getMission().getName(),
            c.getCalculatedAt(), c.isFeasible(), c.getRequiredFuelLb(), c.getRouteLengthNm(),
            c.getWeatherSnapshot().isFallbackUsed());
    }
}
