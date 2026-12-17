package com.casfms.weather;

/** Hava durumu servisinin döndürdüğü değerler (REQ-WX-01). Birimler: knot, derece, °C, hPa. */
public record WeatherData(double windSpeedKt, double windDirectionDeg, double temperatureC, double pressureHpa) {

    /** Servise ulaşılamazsa kullanılan standart atmosfer: rüzgâr yok, 15 °C, 1013.25 hPa (REQ-WX-03). */
    public static final WeatherData STANDARD_ATMOSPHERE = new WeatherData(0, 0, 15, 1013.25);
}
