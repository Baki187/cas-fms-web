package com.casfms.e2e.pages;

import java.util.List;

import org.openqa.selenium.WebDriver;

/** Kullanıcılar ve Yönetici hesapları ekranlarının ortak kısmı; yalnızca testid öneki farklıdır (user / admin). */
abstract class UserManagementPage extends AppPage {

    private final String resource;

    protected UserManagementPage(WebDriver driver, String path, String title, String resource) {
        super(driver, path, title);
        this.resource = resource;
    }

    public void openAddForm() {
        click(resource + "-add-button");
        visible(resource + "-form");
    }

    /** Ekleme formundaki rol seçenekleri. */
    public List<String> formRoleOptions() {
        return optionsOf(resource + "-form-role");
    }

    /** Formu açar, doldurur, kaydeder ve kaydın listeye gelmesini bekler. */
    public void add(String serviceNumber, String rank, String fullName, String roleLabel, String password) {
        openAddForm();
        type(resource + "-form-service-number", serviceNumber);
        type(resource + "-form-rank", rank);
        type(resource + "-form-full-name", fullName);
        select(resource + "-form-role", roleLabel);
        type(resource + "-form-password", password);
        click(resource + "-save-button");
        waitUntilGone(resource + "-form");
        rowId(resource, serviceNumber);
    }

    /** Kullanıcının tablo satırındaki metin; satır yoksa bekler, gelmezse hata verir. */
    public String row(String serviceNumber) {
        return text(resource + "-row-" + rowId(resource, serviceNumber));
    }

    public String roleOf(String serviceNumber) {
        return text(resource + "-role-" + rowId(resource, serviceNumber));
    }

    public String statusOf(String serviceNumber) {
        return text(resource + "-status-" + rowId(resource, serviceNumber));
    }

    /** Satırdaki listeden yeni rolü seçip kaydeder, tablodaki rolün değişmesini bekler. */
    public void changeRole(String serviceNumber, String roleLabel) {
        String id = rowId(resource, serviceNumber);
        select(resource + "-role-select-" + id, roleLabel);
        click(resource + "-role-save-" + id);
        waitForText(resource + "-role-" + id, roleLabel);
    }
}
