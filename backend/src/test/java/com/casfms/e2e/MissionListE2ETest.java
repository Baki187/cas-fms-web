package com.casfms.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.casfms.e2e.pages.MissionListPage;
import com.casfms.e2e.pages.MissionWorkspacePage;
import com.casfms.e2e.pages.PilotMissionDeniedPage;
import com.casfms.e2e.pages.PilotMissionListPage;

/** E2E: planlamacı ve pilot görev listeleri, başka pilotun görevine erişim (ekran 14, 17, 18). */
class MissionListE2ETest extends MissionE2ETestBase {

    @Test
    @Tag("REQ-MSN-01")
    @DisplayName("REQ-MSN-01: Oluşturulan görev listede Taslak rozetiyle görünür ve silinebilir")
    void createdMissionIsListedAndDeleted() {
        String name = newMissionName();
        MissionListPage missions = createDraft(name).openMissions();
        assertThat(missions.statusOf(name)).isEqualTo("Taslak");

        missions.delete(name);

        assertThat(missions.contains(name)).isFalse();
    }

    @Test
    @Tag("REQ-FLOW-02")
    @DisplayName("REQ-FLOW-02: Pilotun listesinde kendisine gönderilen görev vardır, atanmış ama gönderilmemiş taslak yoktur")
    void draftIsNotListedForPilot() {
        String draftName = newMissionName();
        String submittedName = newMissionName();
        createDraft(draftName).assign(AIRCRAFT, PILOT, "0");
        startNewSession();
        createSubmitted(submittedName).logout();

        PilotMissionListPage missions = loginAsPilot().openPilotMissions();

        assertThat(missions.statusOf(submittedName)).isEqualTo("İncelemede");
        assertThat(missions.contains(draftName)).isFalse();
        missions.open(submittedName);
    }

    @Test
    @Tag("REQ-FLOW-02")
    @DisplayName("REQ-FLOW-02: Pilot, başka pilota atanmış görevin adresini yazınca görev yerine hata mesajı görür")
    void otherPilotCannotOpenMissionByAddress() {
        MissionWorkspacePage mission = createSubmitted(newMissionName()); // 300001'e atanmış
        String path = "/pilot/missions/" + mission.id();
        mission.logout();

        loginAs(TestUser.PILOT_2);
        visit(path);

        PilotMissionDeniedPage denied = expectPage(PilotMissionDeniedPage::new);
        assertThat(denied.error()).contains("Bu göreve erişim yetkiniz yok");
        assertThat(denied.visibleMissionParts()).isEmpty();
    }
}
