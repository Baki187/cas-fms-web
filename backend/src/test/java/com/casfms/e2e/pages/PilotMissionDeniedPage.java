package com.casfms.e2e.pages;

import java.util.List;

import org.openqa.selenium.WebDriver;

/** Ekran 18'in erişim engellendiğindeki hâli: görev yerine yalnızca hata mesajı ve geri bağlantısı bulunur. */
public class PilotMissionDeniedPage extends BasePage {

    public PilotMissionDeniedPage(WebDriver driver) {
        super(driver);
        visible("pilot-back");
    }

    public String error() {
        return text("error-banner");
    }

    /** Görev bilgisi taşıyan bölümlerden sayfada bulunanlar; erişim engelliyse boş. */
    public List<String> visibleMissionParts() {
        return List.of("page-title", "mission-status", "pilot-aircraft", "pilot-fuel", "pilot-map", "pilot-route-table",
                "pilot-loadout-table", "pilot-zone-table", "pilot-review-actions").stream()
            .filter(this::isPresent)
            .toList();
    }
}
