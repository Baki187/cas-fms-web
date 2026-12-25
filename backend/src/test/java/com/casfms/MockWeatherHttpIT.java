package com.casfms;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.casfms.weather.HttpWeatherClient;
import com.casfms.weather.WeatherData;

/**
 * Gerçek HTTP: uygulama rastgele bir portta çalışır, HttpWeatherClient test içinde elle oluşturulur ve
 * simülasyon ucuna dış servis gibi bağlanır (REQ-WX-01).
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class MockWeatherHttpIT extends IntegrationTestBase {

    @LocalServerPort
    private int port;

    @Test
    @Tag("REQ-WX-01")
    @DisplayName("REQ-WX-01: HttpWeatherClient simülasyon ucundan LTAT için 31 kt rüzgâr okur")
    void readsSimulatedWeatherOverHttp() {
        HttpWeatherClient client = new HttpWeatherClient("http://localhost:" + port + "/api/mock-weather", 2000);

        WeatherData weather = client.fetch(38.4353, 38.0909);

        // |round(384.353) + round(380.909)| = |384 + 381| = 765; 765 mod 31 = 21 → 10 + 21 = 31 kt
        assertThat(weather.windSpeedKt()).isEqualTo(31);
        // |3844 + 3809| = 7653; 7653 mod 360 = 93°
        assertThat(weather.windDirectionDeg()).isEqualTo(93);
        assertThat(weather.temperatureC()).isEqualTo(15);
        assertThat(weather.pressureHpa()).isEqualTo(1013.25);
    }
}
