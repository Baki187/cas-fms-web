package com.casfms.e2e.pages;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

/** Ekran 1 — Giriş (/login). */
public class LoginPage extends BasePage {

    public LoginPage(WebDriver driver) {
        super(driver);
        waitForPath("/login");
        visible("login-submit");
    }

    /** Formu doldurup gönderir; sonucu beklemez (başarılı giriş veya hata olabilir). */
    public LoginPage submit(String serviceNumber, String password) {
        type("login-service-number", serviceNumber);
        type("login-password", password);
        click("login-submit");
        return this;
    }

    /** Sunucudan gelen giriş hatası. */
    public String error() {
        return text("login-error");
    }

    /** Sicil no alanının altındaki doğrulama hatası. */
    public String serviceNumberError() {
        return text("login-service-number-error");
    }

    /** Sayfa yüklendiğinden beri sunucuya gönderilen giriş isteği sayısı (tarayıcının ağ kayıtlarından). */
    public long loginRequestCount() {
        return (Long) ((JavascriptExecutor) driver).executeScript(
            "return performance.getEntriesByType('resource').filter(e => e.name.endsWith('/api/auth/login')).length");
    }
}
