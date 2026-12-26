package com.casfms.e2e.pages;

import java.util.List;

import org.openqa.selenium.WebDriver;

/** Ekran 11 — Üs / filo / uçak (/admin/fleet); üç sekmeli tek ekran. */
public class FleetPage extends AppPage {

    public FleetPage(WebDriver driver) {
        super(driver, "/admin/fleet", "Üs / filo / uçak");
    }

    public List<String> openBases() {
        return openTab("bases", "base");
    }

    public List<String> openSquadrons() {
        return openTab("squadrons", "squadron");
    }

    public List<String> openAircraft() {
        return openTab("aircraft", "aircraft");
    }

    /** Sekmeyi açar, tablosunun satırlarını döndürür. */
    private List<String> openTab(String tab, String resource) {
        click("fleet-tab-" + tab);
        waitForAttribute("fleet-tab-" + tab, "aria-selected", "true");
        visible(resource + "-table");
        return rowTexts(resource);
    }
}
