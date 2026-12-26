package com.casfms.e2e.pages;

import org.openqa.selenium.WebDriver;

/** Ekran 13 — Planlamacı Panosu (/planner/dashboard). */
public class PlannerDashboardPage extends DashboardPage {

    public PlannerDashboardPage(WebDriver driver) {
        super(driver, "/planner/dashboard");
        visible("dash-card-missions-draft"); // yalnızca bu panoda bulunur
    }
}
