package com.casfms.e2e;

/** Seed ile gelen demo kullanıcılar (docs/seed-data.md). Testler bunların rolünü ve durumunu değiştirmez. */
public enum TestUser {
    SUPER_ADMIN("900001", "Bnb.", "Süper Yönetici", "Süper Yönetici", "/super-admin/dashboard"),
    ADMIN("100001", "Yzb.", "Sistem Yöneticisi", "Yönetici", "/admin/dashboard"),
    PLANNER("200001", "Bnb.", "Planlama Subayı Bir", "Planlama Subayı", "/planner/dashboard"),
    PILOT("300001", "Ütğm.", "Pilot Bir", "Pilot", "/pilot/dashboard"),
    PILOT_2("300002", "Ütğm.", "Pilot İki", "Pilot", "/pilot/dashboard");

    /** Tüm demo kullanıcıların parolası. */
    public static final String PASSWORD = "Test1234!";

    public final String serviceNumber;
    public final String rank;
    public final String fullName;
    /** Arayüzdeki Türkçe rol adı. */
    public final String roleLabel;
    public final String dashboardPath;

    TestUser(String serviceNumber, String rank, String fullName, String roleLabel, String dashboardPath) {
        this.serviceNumber = serviceNumber;
        this.rank = rank;
        this.fullName = fullName;
        this.roleLabel = roleLabel;
        this.dashboardPath = dashboardPath;
    }
}
