package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Ekran 7 — Kullanıcılar (/admin/users). */
public class UsersPage extends UserManagementPage {

    public UsersPage(WebDriver driver) {
        super(driver, "/admin/users", "Kullanıcılar", "user");
    }
}
