package com.casfms.e2e.pages;

import java.util.List;

import org.openqa.selenium.WebDriver;

/** Ekran 12 — Kısıtlı bölge tipleri (/admin/zone-types). */
public class ZoneTypesPage extends AppPage {

    public ZoneTypesPage(WebDriver driver) {
        super(driver, "/admin/zone-types", "Kısıtlı bölge tipleri");
    }

    public List<String> rows() {
        return rowTexts("zone-type");
    }
}
