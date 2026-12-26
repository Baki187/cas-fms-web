package com.casfms.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.casfms.e2e.pages.AdminDashboardPage;
import com.casfms.e2e.pages.PilotDashboardPage;
import com.casfms.e2e.pages.PlannerDashboardPage;
import com.casfms.e2e.pages.SuperAdminDashboardPage;

/** E2E: dört rol panosu (ekran 3, 6, 13, 16). */
class DashboardE2ETest extends MissionE2ETestBase {

    @Test
    @Tag("REQ-DASH-02")
    @DisplayName("REQ-DASH-02: Yönetici panosundaki kartlar envanter sayılarını gösterir")
    void adminDashboardShowsInventoryCounts() {
        AdminDashboardPage dashboard = loginAsAdmin();

        // Seed (docs/seed-data.md): 3 uçak tipi, 6 uçak, 8 mühimmat, 4 SAM tehdit tipi
        assertThat(dashboard.cardValue("aircraft-type-count")).isEqualTo("3");
        assertThat(dashboard.cardValue("aircraft-count")).isEqualTo("6");
        assertThat(dashboard.cardValue("munition-count")).isEqualTo("8");
        assertThat(dashboard.cardValue("zone-type-count")).isEqualTo("4");
    }

    @Test
    @Tag("REQ-DASH-02")
    @DisplayName("REQ-DASH-02: Süper yönetici panosunda her rolün kullanıcı kartı görünür")
    void superAdminDashboardShowsUserCardPerRole() {
        SuperAdminDashboardPage dashboard = loginAsSuperAdmin();

        // Seed: 1 süper yönetici, 1 yönetici
        assertThat(dashboard.cardValue("users-super-admin")).isEqualTo("1");
        assertThat(dashboard.cardValue("users-admin")).isEqualTo("1");
        // Seed: 2 planlamacı, 2 aktif pilot; başka testler kullanıcı ekleyebildiği için alt sınır
        assertThat(Integer.parseInt(dashboard.cardValue("users-planner"))).isGreaterThanOrEqualTo(2);
        assertThat(Integer.parseInt(dashboard.cardValue("users-pilot"))).isGreaterThanOrEqualTo(2);
    }

    @Test
    @Tag("REQ-DASH-02")
    @DisplayName("REQ-DASH-02: Gönderilen görev planlamacı panosunda İncelemede sayısına, pilot panosunda bekleyen listesine girer")
    void submittedMissionAppearsOnBothDashboards() {
        String name = newMissionName();
        createSubmitted(name).logout();

        PlannerDashboardPage planner = loginAsPlanner();
        assertThat(Integer.parseInt(planner.cardValue("missions-pending-review"))).isGreaterThanOrEqualTo(1);
        planner.logout();

        PilotDashboardPage pilot = loginAsPilot();
        assertThat(pilot.pendingMission(name)).contains(name, "İncelemede", "91-0011");
        assertThat(Integer.parseInt(pilot.cardValue("pending-count"))).isGreaterThanOrEqualTo(1);
    }

    @Test
    @Tag("REQ-DASH-01")
    @DisplayName("REQ-DASH-01: Planlamacı panosu açılır, dört görev durumunun kartı görünür")
    void plannerDashboardOpens() {
        PlannerDashboardPage dashboard = loginAsPlanner();

        for (String status : new String[] {"draft", "pending-review", "revision-requested", "approved"}) {
            assertThat(dashboard.cardValue("missions-" + status)).as(status).matches("\\d+");
        }
    }

    @Test
    @Tag("REQ-DASH-01")
    @DisplayName("REQ-DASH-01: Pilot panosu açılır, bekleyen ve onaylanan görev kartları görünür")
    void pilotDashboardOpens() {
        PilotDashboardPage dashboard = loginAsPilot();

        assertThat(dashboard.cardValue("pending-count")).matches("\\d+");
        assertThat(dashboard.cardValue("approved-count")).matches("\\d+");
    }
}
