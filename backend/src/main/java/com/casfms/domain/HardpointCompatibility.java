package com.casfms.domain;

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

/** Bir mühimmatın bir istasyona takılabileceğini belirtir (REQ-INV-02). */
@Entity
@Table(name = "hardpoint_compatibility",
       uniqueConstraints = @UniqueConstraint(columnNames = {"hardpoint_id", "munition_id"}))
@Getter
@Setter
@NoArgsConstructor
public class HardpointCompatibility {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hardpoint_id", nullable = false)
    private Hardpoint hardpoint;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "munition_id", nullable = false)
    private Munition munition;
}
