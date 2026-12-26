package com.casfms.e2e.pages;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** Ekran 22 — Uçuş kartlarım (/pilot/kneeboards). */
public class KneeboardsPage extends AppPage {

    public KneeboardsPage(WebDriver driver) {
        super(driver, "/pilot/kneeboards", "Uçuş kartlarım");
    }

    /** Görevin satır metni; satır yoksa bekler, gelmezse hata verir. */
    public String row(String missionName) {
        return text("kneeboard-row-" + rowId("kneeboard", missionName));
    }

    public boolean downloadEnabled(String missionName) {
        return isEnabled(downloadId(missionName));
    }

    /**
     * "PDF indir" bir bağlantıdır, pasif hâli yoktur; gerçekten çalıştığını görmek için adresi aynı oturumla
     * istenir. Ör. "200 application/pdf".
     */
    public String downloadResponse(String missionName) {
        WebElement link = visible(downloadId(missionName));
        return (String) ((JavascriptExecutor) driver).executeAsyncScript(
            "const done = arguments[1];"
                + "fetch(arguments[0]).then(r => done(r.status + ' ' + r.headers.get('content-type')), e => done(String(e)));",
            link.getDomProperty("href"));
    }

    private String downloadId(String missionName) {
        return "kneeboard-download-" + rowId("kneeboard", missionName);
    }
}
