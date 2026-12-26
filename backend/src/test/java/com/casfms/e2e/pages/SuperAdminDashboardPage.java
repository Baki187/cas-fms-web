package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Ekran 3 — Süper Yönetici Panosu (/super-admin/dashboard). */
public class SuperAdminDashboardPage extends DashboardPage {

    public SuperAdminDashboardPage(WebDriver driver) {
        super(driver, "/super-admin/dashboard");
        visible("dash-card-maintenance"); // yalnızca bu panoda bulunur
    }
}
