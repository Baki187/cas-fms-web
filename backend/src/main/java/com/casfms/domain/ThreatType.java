package com.casfms.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** SAM tehdit tipi (REQ-INV-06). */
@Entity
@Table(name = "threat_type")
@Getter
@Setter
@NoArgsConstructor
public class ThreatType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 50)
    private String name;

    @Column(name = "engagement_radius_nm", nullable = false)
    private double engagementRadiusNm;
}
