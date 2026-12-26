package com.casfms.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.casfms.e2e.pages.AdminAccountsPage;
import com.casfms.e2e.pages.AuditLogsPage;
import com.casfms.e2e.pages.UsersPage;

/** E2E: Kullanıcılar, Denetim kayıtları ve Yönetici hesapları (ekran 7, 8, 4). */
class UserManagementE2ETest extends E2ETestBase {

    private static final String PASSWORD = "Parola123!";

    @Test
    @Tag("REQ-USER-01")
    @DisplayName("REQ-USER-01: Yöneticinin eklediği pilot listede aktif olarak görünür")
    void adminAddsPilot() {
        String serviceNumber = TestData.uniqueServiceNumber();
        String fullName = TestData.uniqueName("E2E Pilot");
        UsersPage users = loginAsAdmin().openUsers();

        users.add(serviceNumber, "Ütğm.", fullName, "Pilot", PASSWORD);

        assertThat(users.row(serviceNumber)).contains(serviceNumber, "Ütğm.", fullName);
        assertThat(users.roleOf(serviceNumber)).isEqualTo("Pilot");
        assertThat(users.statusOf(serviceNumber)).isEqualTo("Aktif");
    }

    @Test
    @Tag("REQ-USER-04")
    @DisplayName("REQ-USER-04: Yöneticinin rol listesinde Yönetici ve Süper Yönetici seçeneği yoktur")
    void adminCannotChooseAdminRoles() {
        UsersPage users = loginAsAdmin().openUsers();
        users.openAddForm();

        assertThat(users.formRoleOptions()).containsExactlyInAnyOrder("Seçiniz", "Planlama Subayı", "Pilot");
    }

    @Test
    @Tag("REQ-USER-02")
    @DisplayName("REQ-USER-02: Rol değişikliği denetim kayıtlarında eski ve yeni rolle görünür")
    void roleChangeIsAudited() {
        // Seed kullanıcısı yerine testin kendi kullanıcısı: rolü değişen seed kullanıcısı diğer testleri bozardı
        String serviceNumber = TestData.uniqueServiceNumber();
        UsersPage users = loginAsAdmin().openUsers();
        users.add(serviceNumber, "Ütğm.", TestData.uniqueName("E2E Rol"), "Pilot", PASSWORD);

        users.changeRole(serviceNumber, "Planlama Subayı");

        AuditLogsPage audit = users.openAuditLogs();
        assertThat(audit.latestRowOf(serviceNumber)).contains("Sistem Yöneticisi (100001)", "Rol değişti");
        assertThat(audit.latestChangeOf(serviceNumber)).isEqualTo("Pilot → Planlama Subayı");

        // Rol geri alınır; bu da ayrı bir kayıttır
        audit.openUsers().changeRole(serviceNumber, "Pilot");
        assertThat(users.openAuditLogs().latestChangeOf(serviceNumber)).isEqualTo("Planlama Subayı → Pilot");
    }

    @Test
    @Tag("REQ-USER-04")
    @DisplayName("REQ-USER-04: Süper yönetici, Yönetici hesapları ekranında yönetici ve süper yöneticiyi görür")
    void superAdminSeesAdminAccounts() {
        AdminAccountsPage admins = loginAsSuperAdmin().openAdminAccounts();

        assertThat(admins.row("100001")).contains("Sistem Yöneticisi");
        assertThat(admins.roleOf("100001")).isEqualTo("Yönetici");
        assertThat(admins.row("900001")).contains("Süper Yönetici");
        assertThat(admins.roleOf("900001")).isEqualTo("Süper Yönetici");
    }
}
