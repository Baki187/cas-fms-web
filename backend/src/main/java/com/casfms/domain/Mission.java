package com.casfms.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Görev. Yükleme, rota noktaları ve tehditler göreve aittir: görevle birlikte kaydedilir/silinir
 * (cascade ALL + orphanRemoval). Pilot ve uçak sonradan atanabilir (REQ-MSN-02).
 */
@Entity
@Table(name = "mission")
@Getter
@Setter
@NoArgsConstructor
public class Mission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private MissionStatus status = MissionStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "planner_id", nullable = false)
    private User planner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pilot_id")
    private User pilot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aircraft_id")
    private Aircraft aircraft;

    /** Hedef üzerinde bekleme süresi, dakika (REQ-CALC-06). */
    @Column(name = "loiter_minutes", nullable = false)
    private int loiterMinutes;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "mission", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MissionLoadout> loadouts = new ArrayList<>();

    @OneToMany(mappedBy = "mission", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sequenceNo ASC")
    private List<Waypoint> waypoints = new ArrayList<>();

    @OneToMany(mappedBy = "mission", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ThreatSite> threatSites = new ArrayList<>();

    @PrePersist
    void onCreate() {
        createdAt = Timestamps.now();
        updatedAt = createdAt;
    }

    /**
     * updatedAt yalnızca görevin İÇERİĞİ değiştiğinde ilerler: ad, uçak, pilot, bekleme süresi, yükleme,
     * rota noktaları, kısıtlı bölgeler. İçeriği değiştiren servis bunu açıkça çağırır.
     *
     * Bilerek @PreUpdate YOK: durum geçişleri (gönder, onayla, revizyon) updatedAt'i değiştirmez. Aksi hâlde
     * "hesaptan sonra görev değişti mi?" kontrolü (updatedAt ≤ calculatedAt, REQ-FLOW-01) revizyon sonrası
     * yeniden gönderimi haksız yere engellerdi.
     */
    public void touch() {
        updatedAt = Timestamps.now();
    }

    // Çift yönlü ilişkinin iki tarafını birlikte güncelleyen yardımcılar

    public void addLoadout(MissionLoadout loadout) {
        loadouts.add(loadout);
        loadout.setMission(this);
    }

    public void addWaypoint(Waypoint waypoint) {
        waypoints.add(waypoint);
        waypoint.setMission(this);
    }

    public void addThreatSite(ThreatSite threatSite) {
        threatSites.add(threatSite);
        threatSite.setMission(this);
    }
}
