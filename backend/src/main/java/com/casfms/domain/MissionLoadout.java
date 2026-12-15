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

/** Görevde bir istasyona yüklenen mühimmat (REQ-MSN-03). Bir istasyona tek mühimmat. */
@Entity
@Table(name = "mission_loadout",
       uniqueConstraints = @UniqueConstraint(columnNames = {"mission_id", "hardpoint_id"}))
@Getter
@Setter
@NoArgsConstructor
public class MissionLoadout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mission_id", nullable = false)
    private Mission mission;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hardpoint_id", nullable = false)
    private Hardpoint hardpoint;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "munition_id", nullable = false)
    private Munition munition;
}
