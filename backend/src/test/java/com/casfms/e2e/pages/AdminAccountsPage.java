package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Ekran 4 — Yönetici hesapları (/super-admin/admins). */
public class AdminAccountsPage extends UserManagementPage {

    public AdminAccountsPage(WebDriver driver) {
        super(driver, "/super-admin/admins", "Yönetici hesapları", "admin");
    }
}
