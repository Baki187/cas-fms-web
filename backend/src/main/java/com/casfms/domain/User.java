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

/** Kullanıcı. Tablo adı app_user: "user" PostgreSQL'de ayrılmış kelimedir. */
@Entity
@Table(name = "app_user")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Askeri sicil numarası (6–10 hane), benzersiz. */
    @Column(name = "service_number", nullable = false, unique = true, length = 10)
    private String serviceNumber;

    /** BCrypt hash'i; düz metin parola saklanmaz (REQ-AUTH-04). */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "rank", nullable = false, length = 30)
    private String rank;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    /** false ise hesap askıdadır (REQ-AUTH-02). */
    @Column(name = "active", nullable = false)
    private boolean active = true;
}
