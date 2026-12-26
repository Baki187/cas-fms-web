package com.casfms.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.casfms.e2e.pages.KneeboardsPage;
import com.casfms.e2e.pages.MissionWorkspacePage;
import com.casfms.e2e.pages.NotificationsPage;
import com.casfms.e2e.pages.PilotDashboardPage;
import com.casfms.e2e.pages.PilotMissionPage;

/** E2E: planlamacı ve pilot arasındaki uçtan uca akışlar (ekran 15, 16, 18, 20, 21, 22). */
class MissionFlowE2ETest extends MissionE2ETestBase {

    @Test
    @Tag("REQ-MSN-01")
    @Tag("REQ-MSN-02")
    @Tag("REQ-MSN-03")
    @Tag("REQ-MSN-04")
    @Tag("REQ-MSN-05")
    @Tag("REQ-CALC-11")
    @Tag("REQ-CALC-14")
    @Tag("REQ-FLOW-01")
    @Tag("REQ-FLOW-03")
    @Tag("REQ-FLOW-05")
    @Tag("REQ-KNEE-02")
    @DisplayName("REQ-MSN-01..05, REQ-CALC-11/14, REQ-FLOW-01/03/05, REQ-KNEE-02: "
        + "Görev oluşturulur, hesaplanır, pilota gönderilir, onaylanır ve uçuş kartı listelenir")
    void missionFromCreationToApproval() {
        String name = newMissionName();

        // 1. 200001 giriş yapar, benzersiz adla yeni görev oluşturur (REQ-MSN-01)
        MissionWorkspacePage mission = loginAsPlanner().openMissions().create(name);
        assertThat(mission.status()).isEqualTo("Taslak");

        // 2. Genel: uçak 91-0011, pilot 300001, bekleme 15 dk (REQ-MSN-02)
        mission.assign(AIRCRAFT, PILOT, "15");

        // 3. Yükleme: istasyon 3 ve 7'ye Mk-82, istasyon 5'e ASELPOD (REQ-MSN-03, REQ-MSN-04)
        mission.openLoadout();
        mission.selectLoad(3, "Mk-82");
        mission.selectLoad(7, "Mk-82");
        mission.selectLoad(5, "ASELPOD Hedefleme Podu");
        // 2A referans senaryosu, beklenen değerler sabittir (seed: docs/seed-data.md):
        //   drag index   = 6 + 6 + 4                            = 16      (REQ-CALC-01)
        //   brüt ağırlık = 19000 + (500 + 500 + 450) + 7000     = 27450   (REQ-CALC-02)
        //   yakıt akışı  = 3000 × (1 + 16 × 0,005)              = 3240    (REQ-CALC-03)
        mission.waitForDragIndex("16");
        assertThat(mission.grossWeightGauge()).isEqualTo("27.450 lb");
        assertThat(mission.fuelFlowGauge()).isEqualTo("3.240 lb/saat");
        mission.saveLoadout();

        // 4. Rota tablosu: LTAT → Giriş Noktası → Görev Noktası → LTAT (REQ-MSN-05)
        mission.openRoute();
        enterRoute(mission);
        assertThat(mission.waypointCount()).isEqualTo(4);
        mission.saveRoute();

        // 5. Hesap: karar UYGUN (REQ-CALC-11)
        mission.openCalc();
        mission.calculate();
        assertThat(mission.verdict()).isEqualTo("UYGUN");

        // 6. Gönder: 5 koşul da ✓; gönderince durum "İncelemede" (REQ-FLOW-01)
        mission.openSubmit();
        assertThat(mission.submitChecks()).containsExactly(true, true, true, true, true);
        mission.submitToPilot();

        // 7. 300001 giriş yapar, panodan göreve en fazla 3 tıklamayla ulaşır (REQ-FLOW-05)
        mission.logout();
        PilotDashboardPage dashboard = loginAsPilot();
        startCountingClicks();
        PilotMissionPage pilotMission = dashboard.openPendingMission(name);
        assertThat(clickCount()).as("girişten görev ekranına tıklama sayısı").isBetween(1, 3);

        // 8. Yakıt eşikleri, rota, kısıtlı bölgeler ve harita aynı ekranda; pilot onaylar (REQ-FLOW-03, REQ-FLOW-05)
        assertThat(pilotMission.bingo()).matches("[\\d.]+ lb");
        assertThat(pilotMission.joker()).matches("[\\d.]+ lb");
        assertThat(pilotMission.routeRows()).hasSize(4);
        assertThat(pilotMission.zones()).contains("Kısıtlı bölge yok");
        pilotMission.waitUntilMapReady();
        pilotMission.approve();

        // 9. Uçuş kartlarım: görev listede, PDF indirilebilir (REQ-KNEE-02)
        KneeboardsPage kneeboards = pilotMission.openKneeboards();
        assertThat(kneeboards.row(name)).contains(name, "91-0011");
        assertThat(kneeboards.downloadEnabled(name)).isTrue();
        assertThat(kneeboards.downloadResponse(name)).startsWith("200 application/pdf");

        // 10. 200001 Hesap geçmişi'nde bu görevin hesabını görür (REQ-CALC-14)
        kneeboards.logout();
        assertThat(loginAsPlanner().openCalculationHistory().latestResultOf(name)).isEqualTo("UYGUN");
    }

    @Test
    @Tag("REQ-FLOW-03")
    @Tag("REQ-NOTIF-01")
    @Tag("REQ-NOTIF-02")
    @DisplayName("REQ-FLOW-03, REQ-NOTIF-01/02: Pilot en az 10 karakterlik notla revizyon ister; "
        + "planlamacı notu ve bildirimi görür, bildirimden görevi açar")
    void pilotRequestsRevision() {
        String name = newMissionName();
        String nineChars = "Rota kısa";
        String note = nineChars + "."; // 10 karakter: sınır değer
        MissionWorkspacePage mission = createSubmitted(name);
        // Önceki bildirimler okundu yapılır; böylece sayaçtaki artış yalnızca bu görevden gelir
        NotificationsPage notifications = mission.openNotifications();
        notifications.markAllRead();
        notifications.logout();

        // Pilot: 9 karakterde gönder pasif, 10 karakterde aktif
        PilotMissionPage pilotMission = loginAsPilot().openPendingMission(name);
        pilotMission.openRevisionForm();
        pilotMission.typeRevisionNote(nineChars);
        assertThat(pilotMission.revisionNoteCounter()).isEqualTo("9 / en az 10");
        assertThat(pilotMission.revisionSubmitEnabled()).isFalse();
        pilotMission.typeRevisionNote(note);
        assertThat(pilotMission.revisionNoteCounter()).isEqualTo("10 / en az 10");
        assertThat(pilotMission.revisionSubmitEnabled()).isTrue();
        pilotMission.submitRevision();
        pilotMission.logout();

        // Planlamacı: bildirim sayısı 0 → 1, "Okunmamış" filtresi bildirimi gösterir
        notifications = loginAsPlanner().openNotifications();
        notifications.waitForUnreadNotifications(1);
        notifications.filterBy("Okunmamış");
        notifications.waitUntilAllItemsAre(false);
        assertThat(notifications.item(name)).contains("Revizyon talebi", name, note);

        // Bildirime tıklayınca görev açılır: durum amber, pilotun notu görünür
        mission = notifications.openMission(name);
        assertThat(mission.status()).isEqualTo("Revizyon İstendi");
        assertThat(mission.statusTone()).isEqualTo("warn");
        assertThat(mission.revisionNote()).contains(PILOT, note);
        mission.waitForUnreadNotifications(0);
    }
}
