package com.casfms.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Uçak tipinin istasyonu (REQ-INV-04). posX/Y/Z: 3D modeldeki konum. */
@Entity
@Table(name = "hardpoint",
       uniqueConstraints = @UniqueConstraint(columnNames = {"aircraft_type_id", "station_no"}))
@Getter
@Setter
@NoArgsConstructor
public class Hardpoint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aircraft_type_id", nullable = false)
    private AircraftType aircraftType;

    @Column(name = "station_no", nullable = false)
    private int stationNo;

    @Column(name = "max_load_lb", nullable = false)
    private double maxLoadLb;

    @Column(name = "pos_x", nullable = false)
    private double posX;

    @Column(name = "pos_y", nullable = false)
    private double posY;

    @Column(name = "pos_z", nullable = false)
    private double posZ;
}
