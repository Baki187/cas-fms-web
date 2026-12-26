package com.casfms.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.casfms.e2e.pages.AircraftTypesPage;
import com.casfms.e2e.pages.FleetPage;
import com.casfms.e2e.pages.MunitionsPage;

/** E2E: yönetici envanter ekranları (ekran 9–12). Beklenen kayıtlar seed'den gelir (docs/seed-data.md). */
class InventoryE2ETest extends E2ETestBase {

    /** Eklenmiş ama henüz silinmemiş yük; test yarıda kalırsa temizlik siler. */
    private String leftoverMunition;

    @AfterEach
    void deleteLeftoverMunition() {
        if (leftoverMunition == null) {
            return;
        }
        startNewSession();
        MunitionsPage munitions = loginAsAdmin().openMunitions();
        if (munitions.contains(leftoverMunition)) {
            munitions.delete(leftoverMunition);
        }
    }

    @Test
    @Tag("REQ-INV-01")
    @DisplayName("REQ-INV-01: Ağırlığı 0 olan harici yük kaydedilmez, hata ağırlık alanının altında görünür")
    void zeroWeightIsRejected() {
        String name = TestData.uniqueName("E2E Yük");
        leftoverMunition = name; // kural bozulur da kayıt eklenirse pano sayıları etkilenmesin
        MunitionsPage munitions = loginAsAdmin().openMunitions();

        munitions.submitNew(name, "Pod", "0", "5");

        assertThat(munitions.weightError()).isEqualTo("Ağırlık 0'dan büyük olmalıdır");
        assertThat(munitions.weightErrorIsBelowField()).isTrue();

        munitions.cancelForm();
        assertThat(munitions.contains(name)).isFalse();
        leftoverMunition = null;
    }

    @Test
    @Tag("REQ-INV-01")
    @DisplayName("REQ-INV-01: Geçerli harici yük eklenir, listede görünür ve silinir")
    void munitionIsAddedAndDeleted() {
        String name = TestData.uniqueName("E2E Yük");
        leftoverMunition = name;
        MunitionsPage munitions = loginAsAdmin().openMunitions();

        munitions.submitNew(name, "Pod", "750", "5");
        munitions.waitUntilSaved();
        assertThat(munitions.row(name)).contains(name, "Pod", "750", "5");

        munitions.delete(name);
        assertThat(munitions.contains(name)).isFalse();
        leftoverMunition = null;
    }

    @Test
    @Tag("REQ-INV-04")
    @DisplayName("REQ-INV-04: Uçak tipi seçilince istasyonları görünür; F-16C Blok 50'de 9 istasyon vardır")
    void selectingAircraftTypeShowsStations() {
        AircraftTypesPage types = loginAsAdmin().openAircraftTypes();
        assertThat(types.detailHint()).isEqualTo("İstasyonlarını görmek için listeden bir uçak tipi seçin.");

        types.selectType("F-16C Blok 50");

        assertThat(types.detail()).contains("F-16C Blok 50 istasyonları");
        assertThat(types.stations()).hasSize(9); // seed: istasyon 1–9
    }

    @Test
    @Tag("REQ-INV-05")
    @DisplayName("REQ-INV-05: Üs, filo ve uçak sekmeleri açılır; uçak sekmesinde 6 uçak vardır")
    void fleetTabsShowRecords() {
        FleetPage fleet = loginAsAdmin().openFleet();

        assertThat(fleet.openBases()).anyMatch(row -> row.contains("LTAT")).anyMatch(row -> row.contains("LTCC"));
        assertThat(fleet.openSquadrons()).anyMatch(row -> row.contains("101. Filo"));
        // Seed: 91-0011, 91-0012, 92-0021, 92-0022, 77-0301, 77-0302
        assertThat(fleet.openAircraft()).hasSize(6).anyMatch(row -> row.contains("91-0011"));
    }

    @Test
    @Tag("REQ-INV-06")
    @DisplayName("REQ-INV-06: Kısıtlı bölge tipleri ekranında 4 kayıt listelenir")
    void zoneTypesAreListed() {
        // Seed: SA-6, SA-8, SA-11, SA-15
        assertThat(loginAsAdmin().openZoneTypes().rows()).hasSize(4)
            .anyMatch(row -> row.contains("SA-6"))
            .anyMatch(row -> row.contains("SA-8"))
            .anyMatch(row -> row.contains("SA-11"))
            .anyMatch(row -> row.contains("SA-15"));
    }
}
