package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Ekran 6 — Yönetici Panosu (/admin/dashboard). */
public class AdminDashboardPage extends DashboardPage {

    public AdminDashboardPage(WebDriver driver) {
        super(driver, "/admin/dashboard");
        visible("dash-card-aircraft-type-count"); // yalnızca bu panoda bulunur
    }
}
