package com.casfms.dto;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import com.casfms.calc.FeasibilityReason;
import com.casfms.domain.FuelCalculation;
import com.casfms.domain.WeatherSnapshot;
import com.casfms.route.RouteFailure;

/**
 * Hesap sonucu (REQ-CALC-11, REQ-CALC-12, REQ-ROUTE-04, REQ-WX-02, REQ-WX-03).
 * Hem "Hesapla" hem "son hesap" uçları bu yanıtı kayıtlı FuelCalculation'dan üretir; ikisi her zaman aynıdır.
 * Yakıt alanları rota/yer hızı nedeniyle hesaplanamadıysa null'dır.
 */
public record CalculationResponse(
    Long id,
    LocalDateTime calculatedAt,
    double totalDragIndex,
    double grossWeightLb,
    double fuelFlowLbPerHr,
    Double groundSpeedKt,
    Double routeLengthNm,
    Double tripFuelLb,
    Double reserveFuelLb,
    Double requiredFuelLb,
    Double bingoFuelLb,
    Double jokerFuelLb,
    boolean feasible,
    List<Coded> reasons,
    Coded routeFailure,
    List<RouteLegView> route,
    Weather weather,
    boolean fallbackUsed,
    List<String> warnings
) {

    public static final String WEATHER_FALLBACK_WARNING = "Hava durumu alınamadı, standart atmosfer kullanıldı";

    /** Kod + Türkçe mesaj (örn. ROUTE_NOT_FOUND / "Kısıtlı bölgelerden kaçınan rota bulunamadı"). */
    public record Coded(String code, String message) {
    }

    public record Weather(double windSpeedKt, double windDirectionDeg, double temperatureC, double pressureHpa,
                          LocalDateTime fetchedAt) {
    }

    public static CalculationResponse from(FuelCalculation c, List<RouteLegView> route) {
        WeatherSnapshot w = c.getWeatherSnapshot();
        RouteFailure failure = c.getRouteFailure() == null ? RouteFailure.NONE : c.getRouteFailure();
        return new CalculationResponse(
            c.getId(), c.getCalculatedAt(),
            c.getTotalDragIndex(), c.getGrossWeightLb(), c.getFuelFlow(), c.getGroundSpeedKt(), c.getRouteLengthNm(),
            c.getTripFuelLb(), c.getReserveFuelLb(), c.getRequiredFuelLb(), c.getBingoFuelLb(), c.getJokerFuelLb(),
            c.isFeasible(),
            reasons(c.getReasons()),
            new Coded(failure.name(), failure.getMessage()),
            route,
            new Weather(w.getWindSpeedKt(), w.getWindDirectionDeg(), w.getTemperatureC(), w.getPressureHpa(),
                w.getFetchedAt()),
            w.isFallbackUsed(),
            w.isFallbackUsed() ? List.of(WEATHER_FALLBACK_WARNING) : List.of());
    }

    /** Kayıtta gerekçeler satır sonuyla ayrılmış kodlardır (FuelCalculation.reasons). */
    static List<Coded> reasons(String stored) {
        if (stored == null || stored.isBlank()) {
            return List.of();
        }
        return Arrays.stream(stored.split("\n"))
            .map(FeasibilityReason::valueOf)
            .map(reason -> new Coded(reason.name(), reason.getMessage()))
            .toList();
    }
}
