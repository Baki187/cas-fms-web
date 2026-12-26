package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Ekran 16 — Pilot Panosu (/pilot/dashboard). */
public class PilotDashboardPage extends DashboardPage {

    public PilotDashboardPage(WebDriver driver) {
        super(driver, "/pilot/dashboard");
        visible("dash-card-pending-count"); // yalnızca bu panoda bulunur
    }

    /** "İnceleme bekleyen görevler" listesindeki satırın metni; görev yoksa bekler, gelmezse hata verir. */
    public String pendingMission(String name) {
        return text("dash-pending-item-" + idByText("dash-pending-item-", name));
    }

    /** Listedeki göreve tıklar (tek tık), görev ekranı açılır. */
    public PilotMissionPage openPendingMission(String name) {
        click("dash-pending-item-" + idByText("dash-pending-item-", name));
        return new PilotMissionPage(driver, name);
    }
}
