package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Ekran 5 — Sistem ayarları (/super-admin/settings): duyuru ve bakım modu. */
public class SystemSettingsPage extends AppPage {

    private static final String TEXT = "setting-announcement-text";
    private static final String ACTIVE = "setting-announcement-active";
    private static final String MAINTENANCE = "setting-maintenance-mode";

    public SystemSettingsPage(WebDriver driver) {
        super(driver, "/super-admin/settings", "Sistem ayarları");
        visible(MAINTENANCE); // ayarlar sunucudan geldi
    }

    /** Metni yazıp kaydeder; metin zaten aynıysa bir şey yapmaz. */
    public void setAnnouncementText(String text) {
        if (text.equals(visible(TEXT).getDomProperty("value"))) {
            return;
        }
        type(TEXT, text);
        click("setting-announcement-save-button");
        waitForToast("Duyuru metni kaydedildi");
    }

    public void setAnnouncementActive(boolean on) {
        toggle(ACTIVE, on);
    }

    /** Açarken onay penceresi çıkar, kapatırken çıkmaz. */
    public void setMaintenanceMode(boolean on) {
        toggle(MAINTENANCE, on);
    }

    private void toggle(String testId, boolean on) {
        if (isOn(testId) == on) {
            return;
        }
        click(testId);
        if (on && testId.equals(MAINTENANCE)) {
            confirm();
        }
        waitForAttribute(testId, "aria-checked", String.valueOf(on));
    }

    private boolean isOn(String testId) {
        return "true".equals(visible(testId).getDomAttribute("aria-checked"));
    }
}
