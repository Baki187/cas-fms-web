package com.casfms.e2e.pages;

import java.util.List;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

/** Ekran 20 — Bildirimler (/notifications). */
public class NotificationsPage extends AppPage {

    public NotificationsPage(WebDriver driver) {
        super(driver, "/notifications", "Bildirimler");
        visible("notifications-page-list");
    }

    /** Tüm bildirimleri okundu yapar, zildeki sayının sıfırlanmasını bekler. */
    public void markAllRead() {
        click("notifications-read-all");
        waitForToast("Tüm bildirimler okundu yapıldı");
        waitForUnreadNotifications(0);
    }

    /** Metni içeren bildirimin metni; bildirim yoksa bekler, gelmezse hata verir. */
    public String item(String text) {
        return text("notifications-item-" + idByText("notifications-item-", text));
    }

    /** Görev adını içeren bildirime tıklar; planlamacıda görev çalışma alanı açılır. */
    public MissionWorkspacePage openMission(String missionName) {
        click("notifications-item-" + idByText("notifications-item-", missionName));
        return new MissionWorkspacePage(driver, missionName);
    }

    public List<String> filterOptions() {
        return optionsOf("notifications-filter");
    }

    public void filterBy(String label) {
        select("notifications-filter", label);
    }

    public String selectedFilter() {
        return new Select(visible("notifications-filter")).getFirstSelectedOption().getText();
    }

    /** Ör. "Toplam 0" (filtreye uyan kayıtlar). */
    public String total() {
        return text("notifications-total");
    }

    /** Listedeki bildirimlerin tümü istenen okunma durumuna gelene kadar bekler (boş liste de uygundur). */
    public void waitUntilAllItemsAre(boolean read) {
        wait.withMessage("Listede filtreye uymayan bildirim var").until(d -> {
            List<WebElement> items = d.findElements(byTestIdPrefix("notifications-item-"));
            boolean loaded = !items.isEmpty() || !d.findElements(byTestId("notifications-empty")).isEmpty();
            return loaded && items.stream()
                .allMatch(item -> String.valueOf(read).equals(item.getDomAttribute("data-read")));
        });
    }
}
