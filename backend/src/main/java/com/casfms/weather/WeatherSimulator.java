package com.casfms.weather;

/**
 * Dış hava durumu servisinin simülasyonu (REQ-WX-01, gereksinimler Ç-4). Saf Java ve DETERMİNİSTİK:
 * aynı koordinat her zaman aynı değeri verir, böylece testler tekrarlanabilir.
 *
 * <pre>
 * windSpeedKt      = 10 + (|round(lat×10) + round(lon×10)| mod 31)    → 10..40 kt
 * windDirectionDeg = |round(lat×100) + round(lon×100)| mod 360         → 0..359°
 * temperatureC     = 15, pressureHpa = 1013.25
 * </pre>
 */
public final class WeatherSimulator {

    static final double TEMPERATURE_C = 15;
    static final double PRESSURE_HPA = 1013.25;

    private WeatherSimulator() {
    }

    public static WeatherData at(double lat, double lon) {
        long speedSeed = Math.abs(Math.round(lat * 10) + Math.round(lon * 10));
        long directionSeed = Math.abs(Math.round(lat * 100) + Math.round(lon * 100));
        return new WeatherData(10 + speedSeed % 31, directionSeed % 360, TEMPERATURE_C, PRESSURE_HPA);
    }
}
