package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Ekran 2 — Yetkisiz erişim (/unauthorized). */
public class UnauthorizedPage extends AppPage {

    public UnauthorizedPage(WebDriver driver) {
        super(driver, "/unauthorized", "Yetkisiz erişim");
    }

    /** "Ana sayfaya dön": kullanıcıyı kendi panosuna götürür. */
    public void goHome() {
        click("unauthorized-home");
    }
}
