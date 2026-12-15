package com.casfms.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Hesap anındaki hava durumu (REQ-WX-02).
 * fallbackUsed = true: servise ulaşılamadı, standart atmosfer kullanıldı (REQ-WX-03).
 */
@Entity
@Table(name = "weather_snapshot")
@Getter
@Setter
@NoArgsConstructor
public class WeatherSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wind_speed_kt", nullable = false)
    private double windSpeedKt;

    @Column(name = "wind_direction_deg", nullable = false)
    private double windDirectionDeg;

    @Column(name = "temperature_c", nullable = false)
    private double temperatureC;

    @Column(name = "pressure_hpa", nullable = false)
    private double pressureHpa;

    @Column(name = "fetched_at", nullable = false)
    private LocalDateTime fetchedAt;

    @Column(name = "fallback_used", nullable = false)
    private boolean fallbackUsed;
}
