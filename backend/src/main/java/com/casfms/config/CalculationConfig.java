package com.casfms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.casfms.calc.MissionCalculator;
import com.casfms.route.RoutePlanner;

/**
 * calc ve route paketleri saf Java'dır (Spring anotasyonu yok, CLAUDE.md kural 2–3).
 * Servislere enjekte edilebilmeleri (ve testte taklit edilebilmeleri) için bean'leri burada tanımlanır.
 */
@Configuration
public class CalculationConfig {

    @Bean
    public MissionCalculator missionCalculator() {
        return new MissionCalculator();
    }

    @Bean
    public RoutePlanner routePlanner() {
        return new RoutePlanner();
    }
}
