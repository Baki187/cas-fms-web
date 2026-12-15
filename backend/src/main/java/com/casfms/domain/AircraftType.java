package com.casfms.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Uçak tipi ve performans verisi (REQ-INV-03). Birimler: lb, lb/saat, knot. */
@Entity
@Table(name = "aircraft_type")
@Getter
@Setter
@NoArgsConstructor
public class AircraftType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 20)
    private AircraftCategory category;

    @Column(name = "empty_weight_lb", nullable = false)
    private double emptyWeightLb;

    @Column(name = "mtow_lb", nullable = false)
    private double mtowLb;

    @Column(name = "internal_fuel_lb", nullable = false)
    private double internalFuelLb;

    @Column(name = "base_fuel_flow_lb_per_hr", nullable = false)
    private double baseFuelFlowLbPerHr;

    @Column(name = "cruise_speed_kt", nullable = false)
    private double cruiseSpeedKt;

    /** 3D model dosya adı (örn. f16.glb). */
    @Column(name = "model_file", length = 100)
    private String modelFile;
}
