package com.casfms.domain;

import java.time.LocalDateTime;

import com.casfms.route.RouteFailure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Bir görevin yakıt hesabı; her hesap ayrı kayıt olarak saklanır (REQ-CALC-12).
 *
 * Drag index, brüt ağırlık ve yakıt akışı her zaman hesaplanabilir (NOT NULL).
 * Rota/yer hızına bağlı değerler (mesafe, sefer, rezerv, gerekli, bingo, joker) rota bulunamadığında
 * veya rüzgâr limiti aşıldığında hesaplanamaz; bu yüzden boş (null) olabilirler.
 */
@Entity
@Table(name = "fuel_calculation")
@Getter
@Setter
@NoArgsConstructor
public class FuelCalculation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mission_id", nullable = false)
    private Mission mission;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "weather_snapshot_id", nullable = false)
    private WeatherSnapshot weatherSnapshot;

    @Column(name = "total_drag_index", nullable = false)
    private double totalDragIndex;

    @Column(name = "gross_weight_lb", nullable = false)
    private double grossWeightLb;

    /** Yakıt akışı, lb/saat (REQ-CALC-03). */
    @Column(name = "fuel_flow", nullable = false)
    private double fuelFlow;

    @Column(name = "trip_fuel_lb")
    private Double tripFuelLb;

    @Column(name = "reserve_fuel_lb")
    private Double reserveFuelLb;

    @Column(name = "required_fuel_lb")
    private Double requiredFuelLb;

    @Column(name = "bingo_fuel_lb")
    private Double bingoFuelLb;

    @Column(name = "joker_fuel_lb")
    private Double jokerFuelLb;

    @Column(name = "route_length_nm")
    private Double routeLengthNm;

    @Column(name = "feasible", nullable = false)
    private boolean feasible;

    /** UYGUN DEĞİL gerekçeleri, satır sonuyla (\n) ayrılmış. Uygunsa boş. */
    @Column(name = "reasons", columnDefinition = "TEXT")
    private String reasons;

    /** Hesaptaki yer hızı, knot (REQ-CALC-05). */
    @Column(name = "ground_speed_kt")
    private Double groundSpeedKt;

    /** Rota bulunamadıysa nedeni; bulunduysa NONE (REQ-ROUTE-02). */
    @Enumerated(EnumType.STRING)
    @Column(name = "route_failure", length = 20)
    private RouteFailure routeFailure;

    /** Çizilecek rota, JSON (REQ-ROUTE-04). Biçim için bkz. V4__calculation_route.sql. */
    @Column(name = "route_path_json", columnDefinition = "TEXT")
    private String routePathJson;

    @Column(name = "calculated_at", nullable = false)
    private LocalDateTime calculatedAt;

    @PrePersist
    void onCreate() {
        if (calculatedAt == null) {
            calculatedAt = Timestamps.now();
        }
    }
}
