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

/** Mühimmat (REQ-INV-01). */
@Entity
@Table(name = "munition")
@Getter
@Setter
@NoArgsConstructor
public class Munition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 20)
    private MunitionCategory category;

    @Column(name = "weight_lb", nullable = false)
    private double weightLb;

    @Column(name = "drag_index", nullable = false)
    private double dragIndex;

    @Column(name = "model_file", length = 100)
    private String modelFile;
}
