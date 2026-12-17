package com.casfms.weather;

/** Hava durumu alınamadı: bağlantı hatası, zaman aşımı, 4xx/5xx veya geçersiz cevap (REQ-WX-03). */
public class WeatherUnavailableException extends RuntimeException {

    public WeatherUnavailableException(String message) {
        super(message);
    }

    public WeatherUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
