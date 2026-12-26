package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Ekran 14 — Görev Listesi (/planner/missions). */
public class MissionListPage extends AppPage {

    public MissionListPage(WebDriver driver) {
        super(driver, "/planner/missions", "Görevlerim");
    }

    /** Yeni görev oluşturur; uygulama görevin çalışma alanını açar. */
    public MissionWorkspacePage create(String name) {
        click("mission-add-button");
        type("mission-form-name", name);
        click("mission-save-button");
        return new MissionWorkspacePage(driver, name);
    }

    public boolean contains(String name) {
        return rowTexts("mission").stream().anyMatch(row -> row.contains(name));
    }

    /** Durum rozetinin metni, ör. "Taslak". */
    public String statusOf(String name) {
        return text("mission-status-" + rowId("mission", name));
    }

    /** Siler, onaylar ve satırın kaybolmasını bekler. */
    public void delete(String name) {
        click("mission-delete-" + rowId("mission", name));
        confirm();
        waitUntilRowGone("mission", name);
    }
}
