package com.casfms.e2e.pages;

import java.util.List;

import org.openqa.selenium.WebDriver;

/** Ekran 10 — Uçak tipleri (/admin/aircraft-types). */
public class AircraftTypesPage extends AppPage {

    public AircraftTypesPage(WebDriver driver) {
        super(driver, "/admin/aircraft-types", "Uçak tipleri");
    }

    /** Tip seçilmeden önce istasyon tablosunun yerinde duran açıklama. */
    public String detailHint() {
        return text("aircraft-type-detail-hint");
    }

    /** Listeden tipi seçer, istasyon panelinin açılmasını bekler. */
    public void selectType(String name) {
        String row = "aircraft-type-row-" + rowId("aircraft-type", name);
        click(row);
        waitForAttribute(row, "data-selected", "true");
        visible("aircraft-type-detail");
    }

    /** Seçili tipin istasyon paneli (başlık dahil). */
    public String detail() {
        return text("aircraft-type-detail");
    }

    public List<String> stations() {
        return rowTexts("hardpoint");
    }
}
