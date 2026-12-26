package com.casfms.e2e.pages;

import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebDriver;

/** Ekran 9 — Harici yükler (/admin/munitions). */
public class MunitionsPage extends AppPage {

    public MunitionsPage(WebDriver driver) {
        super(driver, "/admin/munitions", "Harici yükler");
    }

    /** Ekleme formunu açar, doldurur ve gönderir; sonucu beklemez (kayıt veya alan hatası olabilir). */
    public void submitNew(String name, String categoryLabel, String weightLb, String dragIndex) {
        click("munition-add-button");
        type("munition-form-name", name);
        select("munition-form-category", categoryLabel);
        type("munition-form-weight-lb", weightLb);
        type("munition-form-drag-index", dragIndex);
        click("munition-save-button");
    }

    public void waitUntilSaved() {
        waitForToast("Harici yük eklendi");
        waitUntilGone("munition-form");
    }

    public String weightError() {
        return text("munition-form-weight-lb-error");
    }

    /** Hata metni ağırlık alanının hemen altında mı (aynı hizada, en fazla bir satır aşağıda)? */
    public boolean weightErrorIsBelowField() {
        Rectangle field = visible("munition-form-weight-lb").getRect();
        Rectangle error = visible("munition-form-weight-lb-error").getRect();
        int gap = error.y - (field.y + field.height);
        return gap >= 0 && gap <= field.height && Math.abs(error.x - field.x) <= 2;
    }

    public void cancelForm() {
        click("munition-cancel-button");
        waitUntilGone("munition-form");
    }

    /** Yükün satır metni; satır yoksa bekler, gelmezse hata verir. */
    public String row(String name) {
        return text("munition-row-" + rowId("munition", name));
    }

    public boolean contains(String name) {
        return rowTexts("munition").stream().anyMatch(row -> row.contains(name));
    }

    /** Siler, onaylar ve satırın kaybolmasını bekler. */
    public void delete(String name) {
        click("munition-delete-" + rowId("munition", name));
        confirm();
        waitUntilRowGone("munition", name);
    }
}
