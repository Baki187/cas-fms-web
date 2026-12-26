package com.casfms.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.casfms.e2e.pages.LoginPage;
import com.casfms.e2e.pages.PlannerDashboardPage;
import com.casfms.e2e.pages.SystemSettingsPage;

/** E2E: Sistem ayarları (ekran 5). Ayarlar tüm kullanıcıları etkiler; her testten sonra kapatılır. */
class SystemSettingsE2ETest extends E2ETestBase {

    /** Test başarısız olsa da çalışır: bakım modu açık kalırsa sonraki testlerin girişi reddedilir. */
    @AfterEach
    void restoreSettings() {
        startNewSession();
        SystemSettingsPage settings = loginAsSuperAdmin().openSystemSettings();
        settings.setMaintenanceMode(false);
        settings.setAnnouncementActive(false);
        settings.setAnnouncementText("");
    }

    @Test
    @Tag("REQ-SYS-01")
    @DisplayName("REQ-SYS-01: Yayınlanan duyuru başka bir kullanıcının ekranında görünür, kapatılınca kaybolur")
    void announcementIsShownToOtherUsers() {
        String announcement = TestData.uniqueName("E2E duyurusu: planlı bakım");
        SystemSettingsPage settings = loginAsSuperAdmin().openSystemSettings();
        settings.setAnnouncementText(announcement);
        settings.setAnnouncementActive(true);
        settings.logout();

        PlannerDashboardPage planner = loginAsPlanner();
        assertThat(planner.announcement()).isEqualTo(announcement);
        planner.logout();

        settings = loginAsSuperAdmin().openSystemSettings();
        assertThat(settings.announcement()).isEqualTo(announcement);
        settings.setAnnouncementActive(false);
        settings.waitUntilAnnouncementGone();
    }

    @Test
    @Tag("REQ-SYS-02")
    @DisplayName("REQ-SYS-02: Bakım modu açıkken planlamacı giriş yapamaz, kapatılınca yapar")
    void maintenanceModeBlocksLogin() {
        SystemSettingsPage settings = loginAsSuperAdmin().openSystemSettings();
        settings.setMaintenanceMode(true);

        LoginPage login = settings.logout();
        login.submit(TestUser.PLANNER.serviceNumber, TestUser.PASSWORD);
        assertThat(login.error()).isEqualTo("Sistem bakımda. Lütfen daha sonra tekrar deneyin.");

        settings = loginAsSuperAdmin().openSystemSettings(); // süper yönetici bakımda da girer
        settings.setMaintenanceMode(false);
        settings.logout();

        assertThat(loginAsPlanner().currentRole()).isEqualTo("Planlama Subayı");
    }
}
