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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Denetim kaydı: rol değişikliği, askıya alma vb. (REQ-USER-02, REQ-USER-03), ayar değişikliği (REQ-SYS-03). */
@Entity
@Table(name = "audit_log")
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** İşlemi yapan kullanıcı. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id", nullable = false)
    private User actor;

    /** ROLE_CHANGED, USER_SUSPENDED, USER_ACTIVATED, PASSWORD_CHANGED veya SETTING_CHANGED. */
    @Column(name = "action", nullable = false, length = 50)
    private String action;

    /** İşlemden etkilenen kullanıcı; ayar değişikliğinde boştur. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_user_id")
    private User targetUser;

    /** SETTING_CHANGED kaydında değişen ayarın anahtarı; diğerlerinde boştur. */
    @Column(name = "setting_key", length = 50)
    private String settingKey;

    @Column(name = "old_value", length = 255)
    private String oldValue;

    @Column(name = "new_value", length = 255)
    private String newValue;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Timestamps.now();
    }
}
