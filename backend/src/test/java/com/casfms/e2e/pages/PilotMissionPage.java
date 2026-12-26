package com.casfms.e2e.pages;

import java.util.List;
import java.util.regex.Pattern;

import org.openqa.selenium.WebDriver;

/** Ekran 18 — Pilot Görev Ekranı (/pilot/missions/{id}). */
public class PilotMissionPage extends AppPage {

    private static final Pattern PATH = Pattern.compile("/pilot/missions/\\d+");

    public PilotMissionPage(WebDriver driver, String missionName) {
        super(driver, PATH, missionName);
    }

    public void waitForStatus(String label) {
        waitForText("mission-status", label);
    }

    // --- Tek ekrandaki bilgiler ---

    public String bingo() {
        return text("pilot-bingo");
    }

    public String joker() {
        return text("pilot-joker");
    }

    public List<String> routeRows() {
        return rowTexts("pilot-route");
    }

    /** Bölge tablosu görünür mü? Bölge yoksa içinde "Kısıtlı bölge yok" yazar. */
    public String zones() {
        return text("pilot-zone-table");
    }

    public void waitUntilMapReady() {
        waitForAttribute("pilot-map", "data-ready", "true");
    }

    // --- Karar ---

    /** Onaylar (onay penceresiyle), durumun değişmesini bekler. */
    public void approve() {
        click("review-approve");
        confirm();
        waitForStatus("Onaylandı");
    }

    public void openRevisionForm() {
        click("review-revision");
        visible("review-note");
    }

    public void typeRevisionNote(String note) {
        type("review-note", note);
    }

    /** Ör. "9 / en az 10". */
    public String revisionNoteCounter() {
        return text("review-note-counter");
    }

    public boolean revisionSubmitEnabled() {
        return isEnabled("review-submit");
    }

    public void submitRevision() {
        click("review-submit");
        waitForStatus("Revizyon İstendi");
    }
}
