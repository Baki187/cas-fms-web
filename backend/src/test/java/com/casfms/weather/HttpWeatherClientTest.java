package com.casfms.weather;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.ServerSocket;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.casfms.weather.HttpWeatherClient.RawWeather;

/** Unit test: HTTP istemcisinin hata davranışı ve cevap doğrulaması (REQ-WX-03). */
@Tag("REQ-WX-03")
class HttpWeatherClientTest {

    /** İşletim sisteminden boş bir port alır ve hemen bırakır: o portta dinleyen kimse yoktur. */
    private static int unusedPort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    @Test
    @DisplayName("REQ-WX-03: Ulaşılamayan adres (timeout 300 ms) → WeatherUnavailableException")
    void unreachableServiceThrows() throws IOException {
        HttpWeatherClient client = new HttpWeatherClient("http://localhost:" + unusedPort() + "/api/mock-weather", 300);

        assertThatThrownBy(() -> client.fetch(38.4353, 38.0909))
            .isInstanceOf(WeatherUnavailableException.class);
    }

    @Test
    @DisplayName("REQ-WX-03: Negatif rüzgâr → geçersiz cevap")
    void negativeWindIsInvalid() {
        assertThatThrownBy(() -> HttpWeatherClient.validate(new RawWeather(-1.0, 90.0, 15.0, 1013.25)))
            .isInstanceOf(WeatherUnavailableException.class);
    }

    @Test
    @DisplayName("REQ-WX-03: Eksik (null) alan → geçersiz cevap")
    void nullFieldIsInvalid() {
        assertThatThrownBy(() -> HttpWeatherClient.validate(new RawWeather(20.0, 90.0, null, 1013.25)))
            .isInstanceOf(WeatherUnavailableException.class);
        assertThatThrownBy(() -> HttpWeatherClient.validate(null))
            .isInstanceOf(WeatherUnavailableException.class);
    }

    @Test
    @DisplayName("REQ-WX-03: Yön 360 (0–359 dışı) → geçersiz cevap")
    void direction360IsInvalid() {
        assertThatThrownBy(() -> HttpWeatherClient.validate(new RawWeather(20.0, 360.0, 15.0, 1013.25)))
            .isInstanceOf(WeatherUnavailableException.class);
    }

    @Test
    @DisplayName("REQ-WX-03: Geçerli cevap (sınırlar: rüzgâr 0, yön 359) → doğru WeatherData")
    void validResponseIsParsed() {
        assertThat(HttpWeatherClient.validate(new RawWeather(0.0, 359.0, 15.0, 1013.25)))
            .isEqualTo(new WeatherData(0, 359, 15, 1013.25));
    }
}
