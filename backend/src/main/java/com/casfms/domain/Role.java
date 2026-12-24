package com.casfms.domain;

/** Kullanıcı rolleri, yetki sırasına göre: SUPER_ADMIN > ADMIN > PLANNER, PILOT (REQ-AUTH-03, REQ-AUTH-05). */
public enum Role {
    SUPER_ADMIN,
    ADMIN,
    PLANNER,
    PILOT
}
