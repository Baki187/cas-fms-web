package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Dört rol panosunun ortak kısmı ("Pano"); hangi pano olduğu adresinden anlaşılır. */
public class DashboardPage extends AppPage {

    public DashboardPage(WebDriver driver, String path) {
        super(driver, path, "Pano");
    }

    /** Kartın değeri, ör. cardValue("munition-count"). */
    public String cardValue(String card) {
        return text("dash-card-" + card + "-value");
    }
}
