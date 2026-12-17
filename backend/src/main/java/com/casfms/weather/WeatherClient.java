package com.casfms.weather;

/**
 * Hava durumu servisi. Testlerde Mockito ile taklit edilir (CLAUDE.md, mimari kural 4).
 */
public interface WeatherClient {

    /**
     * @throws WeatherUnavailableException servis ulaşılamaz, hata döner veya geçersiz cevap verirse
     */
    WeatherData fetch(double lat, double lon);
}
