package com.casfms.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Sistem ayarı, anahtar - değer (REQ-SYS-01, REQ-SYS-02). Kayıtlar V7 ile gelir; arayüzden yalnızca değer değişir. */
@Entity
@Table(name = "system_setting")
@Getter
@Setter
@NoArgsConstructor
public class SystemSetting {

    public static final String ANNOUNCEMENT_TEXT = "announcement_text";
    public static final String ANNOUNCEMENT_ACTIVE = "announcement_active";
    public static final String MAINTENANCE_MODE = "maintenance_mode";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "setting_key", nullable = false, unique = true, length = 50)
    private String key;

    @Column(name = "setting_value", nullable = false, length = 255)
    private String value;

    /** Son değiştiren; başlangıç kayıtlarında boştur. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
