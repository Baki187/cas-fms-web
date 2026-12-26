package com.casfms.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.casfms.e2e.pages.MissionWorkspacePage;
import com.casfms.e2e.pages.PilotMissionPage;

/** E2E: Görev Çalışma Alanı (ekran 15). */
class MissionWorkspaceE2ETest extends MissionE2ETestBase {

    // Tema renkleri (frontend/src/index.css), tarayıcının döndürdüğü biçimde
    private static final String OK_GREEN = "rgba(74, 222, 128, 1)"; // #4ade80
    private static final String WARN_AMBER = "rgba(255, 178, 36, 1)"; // #ffb224
    private static final String DANGER_RED = "rgba(255, 107, 97, 1)"; // #ff6b61

    @Test
    @Tag("REQ-FLOW-01")
    @Tag("REQ-CALC-12")
    @DisplayName("REQ-FLOW-01, REQ-CALC-12: Hesaptan sonra yükleme değişirse sonuç eski sayılır ve görev gönderilemez; "
        + "yeni hesap geçmişe eklenir")
    void loadoutChangeMakesCalculationStale() {
        MissionWorkspacePage mission = createCalculated(newMissionName());
        assertThat(mission.staleWarningVisible()).isFalse();

        mission.openLoadout();
        mission.selectLoad(3, "Mk-82");
        mission.saveLoadout();

        mission.openCalc();
        assertThat(mission.staleWarning()).contains("sonuç eski");
        assertThat(mission.staleWarningColor()).isEqualTo(WARN_AMBER);
        assertThat(mission.verdictStale()).isTrue();

        mission.openSubmit();
        assertThat(mission.submitChecks()).containsExactly(true, true, true, true, false);
        assertThat(mission.submitEnabled()).isFalse();
        mission.goToFixOfCheck(5);
        assertThat(mission.isTabSelected("calc")).isTrue();

        // Eski hesap silinmez, yenisi yanına eklenir
        assertThat(mission.calculationCount()).isEqualTo(1);
        mission.calculate();
        assertThat(mission.calculationCount()).isEqualTo(2);
        assertThat(mission.staleWarningVisible()).isFalse();
    }

    @Test
    @Tag("REQ-ROUTE-02")
    @Tag("REQ-VIS-03")
    @DisplayName("REQ-ROUTE-02, REQ-VIS-03: Görev Noktası kısıtlı bölgedeyse karar yeşil UYGUN'dan kırmızı UYGUN DEĞİL'e döner")
    void targetInsideZoneIsInfeasible() {
        MissionWorkspacePage mission = createCalculated(newMissionName());
        assertThat(mission.verdict()).isEqualTo("UYGUN");
        assertThat(mission.verdictColor()).isEqualTo(OK_GREEN);

        mission.openRoute();
        mission.addZone("SA-8 (6 NM)", TARGET_LAT, TARGET_LON);
        mission.saveRoute();
        mission.openCalc();
        mission.calculate();

        assertThat(mission.verdict()).isEqualTo("UYGUN DEĞİL");
        assertThat(mission.verdictColor()).isEqualTo(DANGER_RED);
        assertThat(mission.reasons()).contains("Kısıtlı bölgelerden kaçınan rota bulunamadı");
    }

    @Test
    @Tag("REQ-MSN-07")
    @DisplayName("REQ-MSN-07: Geri al son eklenen noktayı, Temizle tüm noktaları siler")
    void undoAndClearWaypoints() {
        MissionWorkspacePage mission = createDraft(newMissionName());
        mission.openRoute();
        mission.addBase(HOME_BASE);
        mission.addBase("Diyarbakır (LTCC)");
        mission.addBase(HOME_BASE);
        assertThat(mission.waypointCount()).isEqualTo(3);

        mission.undo();
        assertThat(mission.waypointCount()).isEqualTo(2);

        mission.clearWaypoints();
        assertThat(mission.waypointCount()).isZero();
    }

    @Test
    @Tag("REQ-VIS-01")
    @Tag("REQ-VIS-02")
    @DisplayName("REQ-VIS-01/02: 3D hangar açılır; istasyona seçilen yük yanındaki yükleme listesinde görünür")
    void hangarOpensAndSelectedLoadIsListed() {
        MissionWorkspacePage mission = createDraft(newMissionName());
        mission.assign(AIRCRAFT, PILOT, "0");
        mission.openLoadout();
        mission.waitUntilHangarReady();
        assertThat(mission.loadAt(3)).isEqualTo("Boş");

        mission.selectLoad(3, "Mk-82");

        // Seed: Mk-82 500 lb, drag index 6
        assertThat(mission.loadAt(3)).isEqualTo("Mk-82");
        assertThat(mission.loadWeightAt(3)).isEqualTo("500");
        assertThat(mission.loadDragAt(3)).isEqualTo("6");
        mission.waitForDragIndex("6");
        mission.waitUntilHangarReady(); // sahne yükü çizdikten sonra da ayakta
    }

    @Test
    @Tag("REQ-ROUTE-04")
    @DisplayName("REQ-ROUTE-04: Hesaplanan rota haritada çizilir ve eskime uyarısı yoktur; rota değişince uyarı çıkar")
    void calculatedRouteIsDrawnOnMap() {
        MissionWorkspacePage mission = createCalculated(newMissionName());
        mission.openRoute();
        mission.waitUntilMapReady();

        mission.waitUntilRouteDrawn(3); // 4 nokta: LTAT → Giriş → Görev Noktası → LTAT
        assertThat(mission.routeStaleWarningVisible()).isFalse();

        // Karşı kontrol: rota değişince çizgiler eskimiş olur, uyarı görünür
        mission.addBase(HOME_BASE);
        mission.waitForRouteStaleWarning();
        mission.waitUntilRouteLinesStale(3);
    }

    @Test
    @Tag("REQ-MSN-01")
    @DisplayName("REQ-MSN-01: Kaydedilmemiş değişiklik varken sayfadan ayrılmak onay ister; vazgeçilince değişiklik korunur")
    void leavingWithUnsavedChangesAsksForConfirmation() {
        String name = newMissionName();
        MissionWorkspacePage mission = createDraft(name);
        long id = mission.id();
        String changedName = name + " değişti";
        mission.typeName(changedName);

        assertThat(mission.tryToLeave()).contains("Kaydedilmemiş değişiklikler var");
        mission.cancelLeaving();

        assertThat(mission.id()).isEqualTo(id); // adres hâlâ görevin adresi
        assertThat(mission.title()).isEqualTo(name);
        assertThat(mission.nameField()).isEqualTo(changedName);
    }

    @Test
    @Tag("REQ-FLOW-04")
    @DisplayName("REQ-FLOW-04: Onaylanmış görev planlamacıya salt-okunur açılır, kaydet butonları pasiftir")
    void approvedMissionIsReadOnly() {
        String name = newMissionName();
        MissionWorkspacePage mission = createSubmitted(name);
        String path = "/planner/missions/" + mission.id();
        mission.logout();
        PilotMissionPage pilotMission = loginAsPilot().openPendingMission(name);
        pilotMission.approve();
        pilotMission.logout();

        loginAsPlanner();
        visit(path);
        mission = expectPage(driver -> new MissionWorkspacePage(driver, name));

        assertThat(mission.status()).isEqualTo("Onaylandı");
        assertThat(mission.readOnlyBanner()).isEqualTo("Bu görev onaylandı; değiştirilemez.");
        // Kaydet, değişiklik yokken de pasiftir; bu yüzden alanın kendisinin pasif olduğu da kontrol edilir
        assertThat(mission.nameFieldEnabled()).isFalse();
        assertThat(mission.generalSaveEnabled()).isFalse();
        mission.openLoadout();
        assertThat(mission.loadoutSaveEnabled()).isFalse();
        mission.openRoute();
        assertThat(mission.routeSaveEnabled()).isFalse();
        mission.openCalc();
        assertThat(mission.calculateEnabled()).isFalse();
    }
}
