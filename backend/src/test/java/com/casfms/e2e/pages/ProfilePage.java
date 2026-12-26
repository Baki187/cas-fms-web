package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Ekran 19 — Profilim (/profile): hesap bilgileri ve arayüz ayarları sekmeleri. */
public class ProfilePage extends AppPage {

    public ProfilePage(WebDriver driver) {
        super(driver, "/profile", "Profilim");
    }

    public String serviceNumber() {
        return text("profile-service-number");
    }

    public String rank() {
        return text("profile-rank");
    }

    public String fullName() {
        return text("profile-full-name");
    }

    public String role() {
        return text("profile-role");
    }

    /** Arayüz ayarları sekmesini açar, ayarların görünmesini bekler. */
    public void openUiSettings() {
        click("profile-tab-ui");
        waitForAttribute("profile-tab-ui", "aria-selected", "true");
        visible("profile-setting-sidebar-collapsed");
        visible("profile-setting-table-density");
    }

    /** Hesap bilgileri görünür mü? (Diğer sekmede gizlenir.) */
    public boolean accountInfoVisible() {
        return visibleNow("profile-service-number");
    }

    private boolean visibleNow(String testId) {
        return isPresent(testId) && driver.findElement(byTestId(testId)).isDisplayed();
    }
}
