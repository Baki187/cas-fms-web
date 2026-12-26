package com.casfms.e2e;

import com.casfms.e2e.pages.MissionWorkspacePage;

/**
 * Görev verisi gerektiren testlerin ortak hazırlığı. Seed'de görev yoktur: her test kendi görevini arayüzden,
 * benzersiz adla oluşturur. Onaylanan görev silinemediği için (REQ-FLOW-04) görevler ortamda kalır; ortam
 * {@code down -v} ile silinir.
 */
abstract class MissionE2ETestBase extends E2ETestBase {

    // Açılır listelerdeki metinler (docs/seed-data.md)
    protected static final String AIRCRAFT = "91-0011, F-16C Blok 50, 101. Filo";
    protected static final String PILOT = TestUser.PILOT.rank + " " + TestUser.PILOT.fullName;
    protected static final String HOME_BASE = "Malatya Erhaç (LTAT)";
    /** Görev Noktası; UYGUN DEĞİL testinde kısıtlı bölgenin merkezi de burasıdır. */
    protected static final String TARGET_LAT = "38.7000";
    protected static final String TARGET_LON = "39.1000";

    protected static String newMissionName() {
        return TestData.uniqueName("E2E Görev");
    }

    /** 200001 ile giriş yapar, boş (Taslak) görev oluşturur; çalışma alanı açıktır. */
    protected MissionWorkspacePage createDraft(String name) {
        return loginAsPlanner().openMissions().create(name);
    }

    /** LTAT → Giriş Noktası → Görev Noktası → LTAT rotasını tabloya girer; kaydetmez. */
    protected static void enterRoute(MissionWorkspacePage mission) {
        mission.addBase(HOME_BASE);
        mission.addWaypoint("Giriş Noktası", "38.6000", "38.6000");
        mission.addWaypoint("Görev Noktası", TARGET_LAT, TARGET_LON);
        mission.addBase(HOME_BASE);
    }

    /** Uçak ve pilot (300001) atanmış, rotası girilmiş, hesabı UYGUN görev; Hesap sekmesi açıktır. */
    protected MissionWorkspacePage createCalculated(String name) {
        MissionWorkspacePage mission = createDraft(name);
        mission.assign(AIRCRAFT, PILOT, "15");
        mission.openRoute();
        enterRoute(mission);
        mission.saveRoute();
        mission.openCalc();
        mission.calculate();
        return mission;
    }

    /** 300001'e gönderilmiş (İncelemede) görev; planlamacının oturumu açıktır. */
    protected MissionWorkspacePage createSubmitted(String name) {
        MissionWorkspacePage mission = createCalculated(name);
        mission.openSubmit();
        mission.submitToPilot();
        return mission;
    }
}
