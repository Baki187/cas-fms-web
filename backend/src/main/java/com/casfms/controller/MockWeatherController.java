package com.casfms.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.weather.WeatherData;
import com.casfms.weather.WeatherSimulator;

import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * DIŞ SERVİS SİMÜLASYONU (REQ-WX-01, gereksinimler Ç-4): gerçek bir hava durumu API'sinin yerine geçer.
 * Uygulama bu uca HttpWeatherClient ile, sanki dışarıdaki bir servismiş gibi HTTP üzerinden bağlanır.
 * Herkese açıktır (SecurityConfig); oturum gerektirmez.
 */
@RestController
@RequestMapping("/api/mock-weather")
@Tag(name = "Hava Durumu Simülasyonu")
public class MockWeatherController {

    @GetMapping
    public WeatherData weather(@RequestParam double lat, @RequestParam double lon) {
        return WeatherSimulator.at(lat, lon);
    }
}
