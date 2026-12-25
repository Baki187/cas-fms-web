package com.casfms;

import static org.hamcrest.Matchers.hasEntry;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.casfms.weather.WeatherClient;
import com.casfms.weather.WeatherData;
import com.casfms.weather.WeatherUnavailableException;

/** Integration test: sistem durumu; hava durumu servisi kapalıyken de yanıt verir (REQ-WX-03). */
@Tag("REQ-WX-03")
class SystemStatusIT extends ApiTestSupport {

    @MockitoBean private WeatherClient weatherClient;

    @ParameterizedTest(name = "{0} → 200")
    @ValueSource(strings = {"900001", ADMIN, PLANNER, PILOT})
    @DisplayName("REQ-WX-03: Giriş yapmış her rol sistem durumunu ve varsayılan üssün hava durumunu görür")
    void statusForEveryRole(String serviceNumber) throws Exception {
        // Yalnızca LTAT koordinatına (V3__seed_data.sql) cevap verilir: başka üs sorulsaydı sonuç DOWN olurdu
        when(weatherClient.fetch(38.4353, 38.0909)).thenReturn(new WeatherData(20, 90, 15, 1013.25));

        mockMvc.perform(get("/api/system/status").session(sessionOf(serviceNumber)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.server").value("UP"))
            .andExpect(jsonPath("$.weatherService").value("UP"))
            .andExpect(jsonPath("$.maintenanceMode").value(false))
            .andExpect(jsonPath("$.defaultBaseWeather.icao").value("LTAT"))
            .andExpect(jsonPath("$.defaultBaseWeather.windSpeedKt").value(20.0))
            .andExpect(jsonPath("$.defaultBaseWeather.windDirectionDeg").value(90.0))
            .andExpect(jsonPath("$.defaultBaseWeather.temperatureC").value(15.0));
    }

    @Test
    @DisplayName("REQ-WX-03: Hava durumu servisi hata verirse durum DOWN, sistem çalışmaya devam eder")
    void weatherServiceDown() throws Exception {
        when(weatherClient.fetch(anyDouble(), anyDouble())).thenThrow(new WeatherUnavailableException("kapalı"));

        mockMvc.perform(get("/api/system/status").session(sessionOf(PLANNER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.server").value("UP"))
            .andExpect(jsonPath("$.weatherService").value("DOWN"))
            .andExpect(jsonPath("$.maintenanceMode").value(false))
            // Alan yanıtta bulunur ve değeri null'dır
            .andExpect(jsonPath("$", hasEntry("defaultBaseWeather", null)));
    }

    @Test
    @DisplayName("REQ-WX-03: Oturumsuz sistem durumu isteği 401")
    void anonymousIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/system/status")).andExpect(status().isUnauthorized());
    }
}
