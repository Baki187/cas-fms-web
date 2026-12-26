# data-testid Listesi

Selenium testlerinde kullanılacak seçiciler. Tümü `[data-testid="..."]` ile bulunur.
`{id}` veritabanı kimliğidir (ör. `munition-row-12`). Alan adları backend DTO alan adlarının kebab-case halidir
(`weightLb` → `weight-lb`).

## İsimlendirme kuralı

| Öğe | Biçim | Örnek |
|---|---|---|
| Sayfa başlığı | `page-title` | |
| Menü öğesi | `nav-{anahtar}` | `nav-munitions` |
| Form penceresi | `{kaynak}-form` | `munition-form` |
| Form alanı | `{kaynak}-form-{alan}` | `munition-form-weight-lb` |
| Alan hatası | `{kaynak}-form-{alan}-error` | `munition-form-name-error` |
| Buton | `{kaynak}-{eylem}-button` | `munition-add-button`, `munition-save-button`, `munition-cancel-button` |
| Tablo | `{kaynak}-table` | `munition-table` |
| Tablo satırı | `{kaynak}-row-{id}` | `munition-row-12` |
| Satır eylemi | `{kaynak}-{eylem}-{id}` | `munition-edit-12`, `munition-delete-12` |
| Tablo boş / yükleniyor | `{kaynak}-empty`, `{kaynak}-loading` | `munition-empty` |
| Boş tablodaki ekleme butonu | `{kaynak}-empty-action` | `munition-empty-action` |
| Genel hata | `error-banner` (kapat: `error-banner-close`) | |
| Başarı bildirimi | `toast` (3 sn sonra kaybolur) | |
| Onay penceresi | `confirm-dialog`, `confirm-message`, `confirm-yes`, `confirm-no` | |
| Görev durum rozeti | `mission-status` (tek görev ekranı), `mission-status-{id}` (liste/kart) | `data-status` üst öğede: DRAFT / PENDING_REVIEW / APPROVED / REVISION_REQUESTED |

Not: Form penceresi açıkken kaydetme hatasının genel mesajı pencerenin içindeki `error-banner`'da görünür;
listeleme / silme / satır eylemi hataları sayfa başlığının altındaki `error-banner`'dadır. İkisi aynı anda görünmez
(form açılırken sayfa hatası temizlenir).

## Giriş ve ortak yerleşim

| testid | Öğe |
|---|---|
| `login-service-number`, `login-password`, `login-submit` | Giriş formu |
| `maintenance-message` | Oturum bakım modu yüzünden kapatıldı (giriş sayfasında). Bakımda giriş denemesinin 503 mesajı ise `login-error`'dadır |
| `login-service-number-error`, `login-password-error`, `login-error` | Giriş hataları |
| `server-status` | Sunucu durumu (`data-status`: checking / online / offline) |
| `current-user`, `current-role`, `logout-button` | Üst çubuk |
| `topbar-breadcrumb` | Sayfa konumu, ör. "Görevlerim / Suriye / Yükleme" |
| `topbar-weather` | LTAT rüzgâr ve sıcaklık özeti; servis kapalıysa "Hava durumu yok". İlk durum cevabı gelene kadar bulunmaz |
| `user-menu` | Kullanıcı adı ve rolü; tıklayınca `user-menu-list` açılır |
| `user-menu-profile`, `user-menu-ui` | Kullanıcı menüsü (açıkken): Profilim / Arayüz ayarları |
| `side-nav` | Sol menü. Daraltılmışken öğelerin metni yoktur, adı `aria-label` ve `title`'dadır |
| `sidebar-user-card` | Menü altındaki kullanıcı kartı |
| `sidebar-system-status` | Sistem durumu göstergeleri (60 sn'de bir yenilenir) |
| `sidebar-status-server`, `sidebar-status-weather`, `sidebar-status-maintenance` | Tek tek göstergeler (`data-tone`: ok / warn / danger / unknown). Sunucuya ulaşılamazsa yalnızca ilki bulunur |
| `sidebar-collapse` | Menüyü daralt / genişlet (`aria-expanded`) |
| `nav-notifications`, `nav-profile` | Tüm rollerde: Bildirimler, Profilim |
| `nav-dashboard` | Pano: tüm rollerde menünün ilk öğesi, kendi rolünün panosunu açar |
| `nav-users`, `nav-audit-logs`, `nav-munitions`, `nav-aircraft-types`, `nav-fleet`, `nav-zone-types` | ADMIN menüsü (SUPER_ADMIN'de de var) |
| `nav-super-admins`, `nav-super-settings` | Yalnızca SUPER_ADMIN menüsü |
| `system-announcement` | Duyuru bandı (üst çubuğun altında, duyuru aktifken; 60 sn'de bir yenilenir) |
| `nav-missions` | PLANNER menüsü: Görevlerim (`/planner/missions`) |
| `nav-calc-history` | PLANNER menüsü: Hesap geçmişi (`/planner/calculations`) |
| `nav-pilot-missions` | PILOT menüsü: Görevlerim (`/pilot/missions`) |
| `nav-kneeboards` | PILOT menüsü: Uçuş kartlarım (`/pilot/kneeboards`) |
| `unauthorized-home` | Yetkisiz erişim sayfası butonu |

Aktif menü öğesinde `aria-current="page"` bulunur (react-router `NavLink`).

## Bildirim zili (tüm roller)

| testid | Öğe |
|---|---|
| `notification-bell` | Zil butonu (tıklayınca liste açılır/kapanır) |
| `notification-count` | Okunmamış sayısı (0 da gösterilir) |
| `notification-list` | Açılır liste (en yeni 20 bildirim) |
| `notification-item-{id}` | Bildirim (`data-read`: true / false); tıklayınca okundu olur ve ilgili görev açılır (planlamacıda `/planner/missions/{id}`, pilotta `/pilot/missions/{id}`; görevi yoksa sayfada kalır) |
| `notification-read-all` | Tümünü okundu yap |
| `notification-see-all` | Tümünü gör → Bildirimler sayfası |
| `notification-empty`, `notification-error` | Boş liste / hata |

## /notifications — Bildirimler (tüm roller)

Zildeki öğelerle karışmasın diye önek çoğuldur: `notifications-`.

| testid | Öğe |
|---|---|
| `notifications-page-list` | Liste (sayfa başına 20) |
| `notifications-item-{id}` | Bildirim (`data-read`: true / false); tıklama zildekiyle aynı: okundu olur ve ilgili görev açılır |
| `notifications-filter` | Açılır liste; değerler `all` (Tümü), `unread` (Okunmamış), `read` (Okunmuş) |
| `notifications-prev`, `notifications-next` | Önceki / sonraki sayfa (ilk / son sayfada pasif) |
| `notifications-page-info` | "1 / 2" |
| `notifications-total` | "Toplam 25" (filtreye uyan kayıtlar) |
| `notifications-read-all` | Tümünü okundu yap |
| `notifications-empty` | Boş liste |

## /profile — Profilim (tüm roller)

| testid | Öğe |
|---|---|
| `profile-tab-account`, `profile-tab-ui` | Sekmeler: Hesap bilgileri (varsayılan) / Arayüz ayarları (`/profile?tab=ui`) |
| `profile-service-number`, `profile-full-name`, `profile-rank`, `profile-role` | Salt-okunur bilgiler |
| `profile-current-password`, `profile-new-password`, `profile-new-password-confirm` | Parola alanları (+ `-error`) |
| `profile-password-submit` | Parolayı değiştir; başarıda `toast` "Parola değiştirildi" ve alanlar boşalır |
| `profile-setting-sidebar-collapsed` | Menü açılışta daraltılmış anahtarı (`aria-checked`); sayfa yenilenince uygulanır |
| `profile-setting-table-density` | Tablo yoğunluğu: `comfortable` (Rahat) / `compact` (Sıkı); hemen uygulanır |
| `profile-setting-error` | Tarayıcı ayarı saklayamadı |

## Panolar

Kart: `dash-card-{ad}` (tıklayınca ilgili sayfa açılır), karttaki değer: `dash-card-{ad}-value`.

/super-admin/dashboard:

| testid | Öğe |
|---|---|
| `dash-card-users-super-admin`, `dash-card-users-admin`, `dash-card-users-planner`, `dash-card-users-pilot` | Roldeki aktif kullanıcı sayısı |
| `dash-card-users-{rol}-suspended` | Roldeki askıda kullanıcı sayısı |
| `dash-card-maintenance` | Bakım modu: Açık / Kapalı |
| `dash-card-announcement` | Sistem duyurusu: Yayında / Kapalı |

/admin/dashboard:

| testid | Öğe |
|---|---|
| `dash-card-aircraft-type-count`, `dash-card-aircraft-count`, `dash-card-munition-count`, `dash-card-zone-type-count` | Envanter sayıları |
| `dash-card-stations-without-munition` | Hiç uyumlu yükü olmayan istasyon sayısı |

İki yönetici panosunda da:

| testid | Öğe |
|---|---|
| `dash-audit-log-table`, `dash-audit-log-row-{id}`, `dash-audit-log-change-{id}`, `dash-audit-log-empty` | Son 10 denetim kaydı; satır Denetim kayıtları'nı açar |
| `dash-audit-log-all` | Tümünü gör |

/planner/dashboard:

| testid | Öğe |
|---|---|
| `dash-card-missions-draft`, `dash-card-missions-pending-review`, `dash-card-missions-revision-requested`, `dash-card-missions-approved` | Durumdaki görev sayısı |
| `dash-revision-list`, `dash-revision-item-{görevId}`, `dash-revision-empty` | Revizyon bekleyen görevler (ad + pilot notu) → çalışma alanı |
| `dash-calc-list`, `dash-calc-item-{hesapId}`, `dash-calc-empty` | Son 5 hesap (`data-feasible`: true / false) → çalışma alanı |

/pilot/dashboard:

| testid | Öğe |
|---|---|
| `dash-card-pending-count`, `dash-card-approved-count` | İnceleme bekleyen / onaylanan görev sayısı |
| `dash-pending-list`, `dash-pending-item-{görevId}`, `dash-pending-empty` | İnceleme bekleyen görevler → görev ekranı |
| `dash-last-approved`, `dash-last-approved-name`, `dash-last-approved-bingo`, `dash-last-approved-joker`, `dash-last-approved-empty` | Son onaylanan görev, BINGO ve JOKER → görev ekranı |

## /admin/users — Kullanıcılar (kaynak: `user`)

| testid | Öğe |
|---|---|
| `user-table`, `user-row-{id}` | Tablo |
| `user-role-{id}` | Satırdaki rol metni (Türkçe) |
| `user-status-{id}` | Durum rozeti: Aktif / Askıda (`data-tone`: ok / warn) |
| `user-role-select-{id}`, `user-role-save-{id}` | Rol değiştir: açılır liste + kaydet (rol değişmediyse pasif) |
| `user-suspend-{id}` | Askıya al (giriş yapan admin'in kendi satırında pasif) |
| `user-activate-{id}` | Etkinleştir (askıdaki kullanıcıda) |
| `user-add-button` | Kullanıcı ekle |
| `user-form-service-number`, `user-form-full-name`, `user-form-rank`, `user-form-role`, `user-form-password` | Form alanları (+ `-error`) |
| `user-save-button`, `user-cancel-button` | Form butonları |

ADMIN girişinde ADMIN ve SUPER_ADMIN satırlarının tüm eylemleri pasiftir (`disabled`); rol listelerinde yalnızca Planlama Subayı ve Pilot vardır.

## /admin/audit-logs — Denetim kayıtları (kaynak: `audit-log`)

| testid | Öğe |
|---|---|
| `audit-log-table`, `audit-log-row-{id}` | Tablo (en yeni üstte) |
| `audit-log-change-{id}` | "Eski → Yeni" hücresi |

## /super-admin/admins — Yönetici hesapları (kaynak: `admin`)

Kullanıcılar ekranıyla aynı bileşendir; `user` yerine `admin` öneki kullanılır.

| testid | Öğe |
|---|---|
| `admin-table`, `admin-row-{id}`, `admin-role-{id}`, `admin-status-{id}` | Tablo, rol metni, durum rozeti |
| `admin-role-select-{id}`, `admin-role-save-{id}` | Rol değiştir (Yönetici / Süper Yönetici) |
| `admin-suspend-{id}`, `admin-activate-{id}` | Askıya al (kendi satırında pasif) / etkinleştir → `confirm-dialog` |
| `admin-add-button` | Yönetici ekle |
| `admin-form-service-number`, `admin-form-full-name`, `admin-form-rank`, `admin-form-role`, `admin-form-password` | Form alanları (+ `-error`) |
| `admin-save-button`, `admin-cancel-button` | Form butonları |

## /super-admin/settings — Sistem ayarları (kaynak: `setting`)

| testid | Öğe |
|---|---|
| `setting-announcement-text` | Duyuru metni (en fazla 200 karakter) |
| `setting-announcement-counter` | Sayaç ("x / 200") |
| `setting-announcement-save-button` | Metni kaydet (değişiklik yoksa pasif) |
| `setting-announcement-active` | Duyuru aktif anahtarı (`aria-checked`: true / false) |
| `setting-maintenance-mode` | Bakım modu anahtarı (`aria-checked`). Açarken `confirm-dialog`, kapatırken onaysız |

## /admin/munitions — Harici yükler (kaynak: `munition`)

| testid | Öğe |
|---|---|
| `munition-table`, `munition-row-{id}`, `munition-edit-{id}`, `munition-delete-{id}` | Tablo |
| `munition-add-button`, `munition-save-button`, `munition-cancel-button` | Butonlar |
| `munition-form-name`, `munition-form-category`, `munition-form-weight-lb`, `munition-form-drag-index`, `munition-form-model-file` | Form alanları (+ `-error`) |

## /admin/aircraft-types — Uçak tipleri

Tip (kaynak: `aircraft-type`):

| testid | Öğe |
|---|---|
| `aircraft-type-table`, `aircraft-type-row-{id}` | Tablo; satıra tıklayınca seçilir (`data-selected="true"`) |
| `aircraft-type-edit-{id}`, `aircraft-type-delete-{id}` | Satır eylemleri |
| `aircraft-type-add-button`, `aircraft-type-save-button`, `aircraft-type-cancel-button` | Butonlar |
| `aircraft-type-form-name`, `-category`, `-empty-weight-lb`, `-mtow-lb`, `-internal-fuel-lb`, `-base-fuel-flow-lb-per-hr`, `-cruise-speed-kt`, `-model-file` | Form alanları (`aircraft-type-form-` önekiyle, + `-error`) |
| `aircraft-type-detail` | Seçili tipin istasyon paneli |
| `aircraft-type-detail-hint` | Tip seçilmemişken gösterilen bilgi |

İstasyon (kaynak: `hardpoint`):

| testid | Öğe |
|---|---|
| `hardpoint-table`, `hardpoint-row-{id}`, `hardpoint-edit-{id}`, `hardpoint-delete-{id}` | Tablo |
| `hardpoint-compatibility-{id}` | Uyumluluk düzenleyicisini açar |
| `hardpoint-add-button`, `hardpoint-save-button`, `hardpoint-cancel-button` | Butonlar |
| `hardpoint-form-station-no`, `hardpoint-form-max-load-lb`, `hardpoint-form-pos-x`, `hardpoint-form-pos-y`, `hardpoint-form-pos-z` | Form alanları (+ `-error`) |

Uyumluluk (kaynak: `compatibility`):

| testid | Öğe |
|---|---|
| `compatibility-form` | Pencere |
| `compatibility-munition-{munitionId}` | Harici yük onay kutusu |
| `compatibility-save-button`, `compatibility-cancel-button` | Butonlar |

## /admin/fleet — Üs / filo / uçak

| testid | Öğe |
|---|---|
| `fleet-tab-bases`, `fleet-tab-squadrons`, `fleet-tab-aircraft` | Sekmeler (`aria-selected`) |

Üs (kaynak: `base`): `base-table`, `base-row-{id}`, `base-edit-{id}`, `base-delete-{id}`, `base-add-button`,
`base-save-button`, `base-cancel-button`, alanlar `base-form-name`, `base-form-icao-code`, `base-form-latitude`,
`base-form-longitude`.

Filo (kaynak: `squadron`): `squadron-table`, `squadron-row-{id}`, `squadron-edit-{id}`, `squadron-delete-{id}`,
`squadron-add-button`, `squadron-save-button`, `squadron-cancel-button`, alanlar `squadron-form-name`,
`squadron-form-air-base-id` (açılır liste).

Uçak (kaynak: `aircraft`): `aircraft-table`, `aircraft-row-{id}`, `aircraft-edit-{id}`, `aircraft-delete-{id}`,
`aircraft-add-button`, `aircraft-save-button`, `aircraft-cancel-button`, alanlar `aircraft-form-tail-number`,
`aircraft-form-aircraft-type-id`, `aircraft-form-squadron-id` (açılır listeler).

## /admin/zone-types — Kısıtlı bölge tipleri (kaynak: `zone-type`, backend: threat-types)

`zone-type-table`, `zone-type-row-{id}`, `zone-type-edit-{id}`, `zone-type-delete-{id}`, `zone-type-add-button`,
`zone-type-save-button`, `zone-type-cancel-button`, alanlar `zone-type-form-name`, `zone-type-form-engagement-radius-nm`.

## /planner/missions — Görev listesi (kaynak: `mission`)

| testid | Öğe |
|---|---|
| `mission-table`, `mission-row-{id}` | Tablo; satıra tıklayınca çalışma alanı açılır |
| `mission-status-{id}` | Durum rozeti (Taslak / İncelemede / Onaylandı / Revizyon İstendi) |
| `mission-last-calc-{id}` | Son hesap: UYGUN / UYGUN DEĞİL / — |
| `mission-delete-{id}` | Sil (yalnızca Taslak / Revizyon İstendi) → ConfirmDialog |
| `mission-add-button`, `mission-empty-action` | Yeni görev (ikincisi yalnızca liste boşken) |
| `mission-form`, `mission-form-name`, `mission-form-loiter-minutes`, `mission-save-button`, `mission-cancel-button` | Yeni görev formu (+ `-error`); oluşturunca çalışma alanına gider |

## /planner/missions/{id} — Görev çalışma alanı

`?tab=calc` (veya diğer sekme anahtarları) ilgili sekmeyi açar.
Kaydedilmemiş değişiklik varken sayfadan ayrılma (menü, bildirim, geri, çıkış) `confirm-dialog` açar: `confirm-yes` çıkar, `confirm-no` sayfada kalır.

Üst kısım:

| testid | Öğe |
|---|---|
| `page-title` | Görev adı |
| `mission-status` | Durum rozeti |
| `mission-back` | ← Görevlerim |
| `mission-readonly-banner` | İncelemede / Onaylandı: "… değiştirilemez." (tüm alanlar ve Kaydet butonları pasif) |
| `mission-revision-note` | Revizyon İstendi: pilotun son revizyon notu (sarı bant) |
| `mission-tab-general`, `mission-tab-loadout`, `mission-tab-route`, `mission-tab-calc`, `mission-tab-submit` | Sekmeler (`aria-selected`) |
| `mission-tab-{sekme}-dirty` | Sekmede kaydedilmemiş değişiklik noktası (yalnızca general / loadout / route) |

Genel sekmesi:

| testid | Öğe |
|---|---|
| `mission-form-name`, `mission-form-aircraft-id`, `mission-form-pilot-id`, `mission-form-loiter-minutes` | Alanlar (+ `-error`) |
| `mission-summary` | Görev özeti (salt-okunur) |
| `mission-general-save-button` | Kaydet (değişiklik yoksa pasif). Uçak TİPİ değişiyorsa önce `confirm-dialog` |

Yükleme sekmesi:

| testid | Öğe |
|---|---|
| `loadout-no-aircraft` | "Önce Genel sekmesinden uçak seçin." |
| `loadout-table` | İstasyon tablosu |
| `loadout-station-{no}` | İstasyon satırı (no = istasyon numarası) |
| `loadout-select-{no}` | Yük seçimi (yalnızca uyumlu yükler + "Boş") |
| `loadout-weight-{no}`, `loadout-drag-{no}` | Seçilen yükün ağırlığı / drag index'i |
| `loadout-save-button` | Kaydet |
| `loadout-gauges` | Canlı gösterge paneli (seçimden 300 ms sonra güncellenir) |
| `gauge-drag-index`, `gauge-gross-weight`, `gauge-fuel-flow` | Göstergeler |
| `gauge-weight-bar` | Brüt ağırlık / MTOW çubuğu (`data-level`: ok / warn (> %90) / danger (> %100)) |
| `gauge-warnings` | Uyarı listesi |
| `gauge-error` | Önizleme isteği hatası |
| `loadout-station-{no}[data-selected]` | 3D'de tıklanan veya seçim kutusu odaktaki istasyon satırı (`true` / `false`) |

3D hangar (Yükleme sekmesinde ve pilot ekranında aynı bileşen):

| testid | Öğe |
|---|---|
| `hangar-canvas` | Sahne kapsayıcısı (`data-ready`: true / false). Selenium `data-ready="true"` bekler |
| `hangar-loading` | Yükleniyor göstergesi |
| `hangar-view-front`, `hangar-view-side`, `hangar-view-top`, `hangar-view-free` | Hazır kamera açıları (`aria-pressed`) |
| `hangar-debug-{no}` | İstasyon numarası işaretçisi (yalnızca adreste `?debug=1` varken) |
| `hangar-error` | 3D görünüm açılamadı (WebGL yok veya dosya indirilemedi) |
| `hangar-no-model` | Uçak tipinin 3D modeli tanımlı değil |

Rota ve kısıtlı bölgeler sekmesi (`{sıra}` 1'den başlar):

| testid | Öğe |
|---|---|
| `waypoint-table`, `waypoint-row-{sıra}`, `waypoint-empty` | Rota noktaları |
| `waypoint-type-{sıra}`, `waypoint-lat-{sıra}`, `waypoint-lon-{sıra}` | Tip (açılır liste), enlem, boylam |
| `waypoint-up-{sıra}`, `waypoint-down-{sıra}`, `waypoint-delete-{sıra}` | Yukarı / aşağı taşı, sil |
| `waypoint-add-button` | Boş nokta ekle (tip: Görev Noktası) |
| `waypoint-add-base` | Açılır liste: seçilen üs koordinatlarıyla BASE satırı eklenir |
| `waypoint-undo` | Geri al (son 50 değişiklik; rota ve bölge değişiklikleri) |
| `waypoint-clear` | Temizle → `confirm-dialog` (tüm rota noktaları) |
| `zone-table`, `zone-row-{sıra}`, `zone-empty` | Kısıtlı bölgeler |
| `zone-type-{sıra}`, `zone-lat-{sıra}`, `zone-lon-{sıra}`, `zone-delete-{sıra}` | Tip (yarıçapıyla), merkez enlem/boylam, sil |
| `zone-add-button` | Bölge ekle |
| `route-warnings` | İstemci tarafı uyarılar (ilk/son nokta Üs değil, Görev Noktası yok, koordinat aralık dışı) |
| `route-save-button` | Kaydet |

Harita (Rota sekmesinde ve pilot ekranında aynı bileşen):

| testid | Öğe |
|---|---|
| `mission-map` | Planlamacı haritası kapsayıcısı (`data-ready`: harita ve katmanlar hazır olunca true; altlık karoları beklenmez) |
| `map-mode-pan`, `map-mode-waypoint`, `map-mode-zone` | Gezin (varsayılan) / Nokta ekle / Bölge ekle (`aria-pressed`) |
| `map-waypoint-type` | Eklenecek nokta tipi (yalnızca Nokta ekle modunda) |
| `map-zone-type` | Eklenecek bölge tipi (yalnızca Bölge ekle modunda) |
| `map-undo`, `map-clear` | Geri al / Temizle (tablodakilerle aynı işlev) |
| `map-fit` | Sığdır |
| `map-waypoint-{sıra}` | Rota noktası işaretçisi |
| `map-zone-{sıra}` | Bölge merkezi işaretçisi |
| `map-base-{icao}` | Katalogdaki üs (yalnızca planlamacı) |
| `map-cursor-coords` | İmlecin altındaki koordinat (yalnızca planlamacı) |
| `map-route-line` | Hesaplanan rotanın çizgisi, bacak başına bir öğe (`data-stale`: rota hesaptan sonra değiştiyse true) |
| `map-route-stale` | "Rota değişti, yeniden hesaplayın" |
| `map-route-error` | Rota bulunamadı mesajı |
| `map-loading`, `map-error` | Harita paketi yükleniyor / açılamadı |

Selenium senaryoları rota/bölge girişini TABLO üzerinden yapar; harita yalnızca görünürlük, data-ready ve `map-route-line` kontrolü için kullanılır.

Hesap sekmesi:

| testid | Öğe |
|---|---|
| `calc-run-button` | Hesapla (salt-okunur modda pasif) |
| `calc-unsaved-warning` | Kaydedilmemiş değişiklik uyarısı |
| `calc-stale-warning` | Görev son hesaptan sonra değişti; gösterilen sonuç eski |
| `calc-empty` | Henüz hesap yok |
| `calc-result` | UYGUN / UYGUN DEĞİL (`data-feasible`: true / false; `data-stale`: sonuç eskiyse true) |
| `calc-reasons` | Gerekçeler (rota hatası mesajı dahil) |
| `calc-gross-weight`, `calc-drag-index`, `calc-fuel-flow`, `calc-ground-speed`, `calc-route-length`, `calc-trip-fuel`, `calc-reserve-fuel`, `calc-required-fuel`, `calc-bingo-fuel`, `calc-joker-fuel` | Değerler |
| `calc-fuel-bar` | Gerekli yakıt / iç yakıt kapasitesi çubuğu (`data-level`) |
| `calc-weather`, `calc-wind-speed`, `calc-wind-direction`, `calc-temperature`, `calc-pressure` | Hava durumu |
| `calc-warnings` | Uyarılar (standart atmosfer uyarısı amber) |
| `calc-history-table`, `calc-history-row-{id}`, `calc-history-empty` | Hesap geçmişi |

Gönder sekmesi:

| testid | Öğe |
|---|---|
| `submit-check-1` … `submit-check-5` | Koşullar (`data-ok`: true / false), backend ile aynı sıra |
| `submit-goto-{no}` | Sağlanmayan koşulun bağlantısı: ilgili sekmeyi açar |
| `submit-unsaved-warning` | Kaydedilmemiş değişiklik uyarısı |
| `submit-button` | Pilota gönder (5 koşul da ✓ ise aktif) |
| `review-table`, `review-row-{id}`, `review-empty` | İnceleme geçmişi |

## /planner/calculations — Hesap geçmişi (kaynak: `calc-history`)

Hesap sekmesindeki geçmiş tablosuyla aynı öneki kullanır; iki tablo farklı sayfalardadır.

| testid | Öğe |
|---|---|
| `calc-history-table`, `calc-history-row-{id}` | Tablo (en yeni üstte, sayfa başına 20); satır görevin Hesap sekmesini açar |
| `calc-history-result-{id}` | Karar rozeti: UYGUN / UYGUN DEĞİL |
| `calc-history-fallback-{id}` | "Standart atmosfer" uyarısı (yalnızca hava durumu alınamamışsa) |
| `calc-history-filter-result` | Açılır liste; değerler `all`, `feasible`, `infeasible` |
| `calc-history-filter-from`, `calc-history-filter-to` | Tarih aralığı (iki uç dahil); ters aralıkta `calc-history-filter-to-error` |
| `calc-history-prev`, `calc-history-next`, `calc-history-page-info` | Sayfalama |
| `calc-history-total` | "Toplam 25" (filtreye uyan kayıtlar) |
| `calc-history-empty` | "Henüz hesap yapılmadı."; filtre varken "Filtreye uyan hesap yok." |

## /pilot/missions — Pilot görev listesi

| testid | Öğe |
|---|---|
| `pilot-mission-card-{id}` | Görev kartı (tek tıkla detay) |
| `mission-status-{id}` | Karttaki durum rozeti |
| `pilot-mission-result-{id}`, `pilot-mission-bingo-{id}` | Karttaki son hesap kararı ve BINGO |
| `pilot-mission-empty` | Atanmış görev yok |

## /pilot/missions/{id} — Pilot görev ekranı (tek ekran)

| testid | Öğe |
|---|---|
| `page-title`, `mission-status`, `pilot-aircraft`, `pilot-back` | Üst kısım |
| `pilot-loiter` | Bekleme süresi |
| `pilot-fuel` | Yakıt eşikleri bloğu |
| `pilot-fuel-bar` | Yakıt şeridi (gerekli yakıt, BINGO, JOKER / iç yakıt kapasitesi) |
| `pilot-bingo`, `pilot-joker`, `pilot-required-fuel`, `pilot-internal-fuel` | Yakıt değerleri |
| `pilot-calc-result` | Son hesap kararı |
| `pilot-route-table`, `pilot-route-row-{sıra}` | Rota |
| `pilot-loadout-table`, `pilot-loadout-row-{istasyonNo}` | Yükleme |
| `pilot-zone-table`, `pilot-zone-row-{sıra}` | Kısıtlı bölgeler |
| `pilot-weather`, `pilot-wind-speed`, `pilot-wind-direction`, `pilot-temperature`, `pilot-pressure`, `pilot-warnings` | Hava durumu |
| `pilot-map` | Salt-okunur harita (`data-ready`); `map-fit`, `map-route-line`, `map-waypoint-{sıra}`, `map-zone-{sıra}` |
| `pilot-hangar` | "Yükleme görünümü (3D)" bölümü (3D, salt-okunur) |
| `pilot-hangar-toggle` | Bölümü açar / kapatır (`aria-expanded`, varsayılan kapalı) |
| `review-table`, `review-row-{id}` | İnceleme geçmişi |
| `pilot-review-actions` | Karar bloğu (yalnızca İncelemede) |
| `review-approve` | Onayla → `confirm-dialog` → `confirm-yes` |
| `review-revision` | Revizyon talep et → not alanını açar |
| `review-note`, `review-note-counter` | Gerekçe + sayaç ("x / en az 10"; boşluklar sayılmaz) |
| `review-submit`, `review-cancel` | Gönder (10 karakterin altında pasif) / Vazgeç |
| `kneeboard-download` | Uçuş kartını indir (PDF) (yalnızca Onaylandı) |

## /pilot/kneeboards — Uçuş kartlarım (kaynak: `kneeboard`)

| testid | Öğe |
|---|---|
| `kneeboard-table`, `kneeboard-row-{görevId}` | Onaylanan görevler, son onaylanan üstte |
| `kneeboard-download-{görevId}` | PDF indir |
| `kneeboard-empty` | "Henüz onaylanmış göreviniz yok." |
