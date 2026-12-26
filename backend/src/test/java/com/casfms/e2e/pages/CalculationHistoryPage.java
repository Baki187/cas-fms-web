package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Ekran 21 — Hesap geçmişi (/planner/calculations). */
public class CalculationHistoryPage extends AppPage {

    public CalculationHistoryPage(WebDriver driver) {
        super(driver, "/planner/calculations", "Hesap geçmişi");
    }

    /** Görevin en yeni hesabının karar rozeti; hesap yoksa bekler, gelmezse hata verir. */
    public String latestResultOf(String missionName) {
        return text("calc-history-result-" + rowId("calc-history", missionName));
    }
}
