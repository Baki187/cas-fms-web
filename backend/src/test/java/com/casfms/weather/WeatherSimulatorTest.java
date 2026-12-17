package com.casfms.weather;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Unit test: simüle hava durumu formülü (REQ-WX-01). */
@Tag("REQ-WX-01")
class WeatherSimulatorTest {

    @Test
    @DisplayName("REQ-WX-01: LTAT (38.4353, 38.0909) için rüzgâr 31 kt, yön 93°")
    void ltatReference() {
        WeatherData weather = WeatherSimulator.at(38.4353, 38.0909);

        // Rüzgâr: round(384.353) = 384, round(380.909) = 381 → |384 + 381| = 765; 765 mod 31 = 21 → 10 + 21 = 31 kt
        assertThat(weather.windSpeedKt()).isEqualTo(31);
        // Yön: round(3843.53) = 3844, round(3809.09) = 3809 → |3844 + 3809| = 7653; 7653 mod 360 = 93°
        assertThat(weather.windDirectionDeg()).isEqualTo(93);
        assertThat(weather.temperatureC()).isEqualTo(15);
        assertThat(weather.pressureHpa()).isEqualTo(1013.25);
    }

    @Test
    @DisplayName("REQ-WX-01: Aynı koordinat her zaman aynı sonucu verir (deterministik)")
    void sameCoordinateSameResult() {
        assertThat(WeatherSimulator.at(37.894, 40.201)).isEqualTo(WeatherSimulator.at(37.894, 40.201));
    }

    @ParameterizedTest(name = "({0}, {1})")
    @CsvSource({"0, 0", "38.4353, 38.0909", "37.894, 40.201", "-33.9, 18.4", "89.99, 179.99", "-89.99, -179.99",
                "12.34, -56.78"})
    @DisplayName("REQ-WX-01: Rüzgâr 10–40 kt, yön 0–359° aralığında")
    void valuesStayInRange(double lat, double lon) {
        WeatherData weather = WeatherSimulator.at(lat, lon);

        assertThat(weather.windSpeedKt()).isBetween(10.0, 40.0);
        assertThat(weather.windDirectionDeg()).isBetween(0.0, 359.0);
    }
}
