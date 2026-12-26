package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Ekran 8 — Denetim kayıtları (/admin/audit-logs). */
public class AuditLogsPage extends AppPage {

    public AuditLogsPage(WebDriver driver) {
        super(driver, "/admin/audit-logs", "Denetim kayıtları");
    }

    /** Hedefi bu kullanıcı olan en yeni kaydın satır metni. */
    public String latestRowOf(String serviceNumber) {
        return text("audit-log-row-" + rowId("audit-log", serviceNumber));
    }

    /** Aynı kaydın "Eski → Yeni" hücresi. */
    public String latestChangeOf(String serviceNumber) {
        return text("audit-log-change-" + rowId("audit-log", serviceNumber));
    }
}
