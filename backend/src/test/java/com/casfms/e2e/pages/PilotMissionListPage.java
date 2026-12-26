package com.casfms.e2e.pages;

import java.util.List;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** Ekran 17 — Pilot Görev Listesi (/pilot/missions); görevler kart olarak listelenir. */
public class PilotMissionListPage extends AppPage {

    private static final String CARD = "pilot-mission-card-";

    public PilotMissionListPage(WebDriver driver) {
        super(driver, "/pilot/missions", "Görevlerim");
    }

    /** Kartlar yüklenene kadar bekler. */
    public boolean contains(String missionName) {
        return wait.withMessage("Görev kartları yüklenmedi").until(d -> {
            List<WebElement> cards = d.findElements(byTestIdPrefix(CARD));
            if (cards.isEmpty() && d.findElements(byTestId("pilot-mission-empty")).isEmpty()) {
                return null;
            }
            return cards.stream().map(WebElement::getText).toList();
        }).stream().anyMatch(card -> card.contains(missionName));
    }

    /** Karttaki durum rozetinin metni. */
    public String statusOf(String missionName) {
        return text("mission-status-" + idByText(CARD, missionName));
    }

    public PilotMissionPage open(String missionName) {
        click(CARD + idByText(CARD, missionName));
        return new PilotMissionPage(driver, missionName);
    }
}
