package com.casfms.dto;

import com.casfms.domain.AirBase;
import com.casfms.weather.WeatherData;

/** Sistem durumu. defaultBaseWeather, hava durumu alınamadıysa null (REQ-WX-03). */
public record SystemStatusResponse(
    ServiceStatus server,
    ServiceStatus weatherService,
    boolean maintenanceMode,
    BaseWeather defaultBaseWeather
) {

    public enum ServiceStatus {
        UP, DOWN
    }

    /** Varsayılan üsteki anlık hava durumu. */
    public record BaseWeather(String icao, double windSpeedKt, double windDirectionDeg, double temperatureC) {

        public static BaseWeather from(AirBase base, WeatherData weather) {
            return new BaseWeather(base.getIcaoCode(), weather.windSpeedKt(), weather.windDirectionDeg(),
                weather.temperatureC());
        }
    }
}
