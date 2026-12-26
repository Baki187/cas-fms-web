# Ekran Listesi

Uygulamadaki tüm ekranlar. Selenium aşamasında "her sayfaya en az bir test" kontrolü bu listeyle yapılır.
Sekmeler (ör. görev çalışma alanındaki Genel / Yükleme / Rota / Hesap / Gönder) ve açılır pencereler ayrı ekran sayılmaz.

| # | Ekran adı | Adres (route) | Erişen roller | Sayfa başlığı `data-testid` | Selenium testi |
|---:|---|---|---|---|---|
| 1 | Giriş | `/login` | Herkes (oturumsuz) | yok; form `login-submit` ile tanınır | `LoginE2ETest` |
| 2 | Yetkisiz erişim | `/unauthorized` | Tüm roller | `page-title` ("Yetkisiz erişim") | `LoginE2ETest` |
| 3 | Süper Yönetici Panosu | `/super-admin/dashboard` | SUPER_ADMIN | `page-title` ("Pano") | `DashboardE2ETest` |
| 4 | Yönetici hesapları | `/super-admin/admins` | SUPER_ADMIN | `page-title` ("Yönetici hesapları") | `UserManagementE2ETest` |
| 5 | Sistem ayarları | `/super-admin/settings` | SUPER_ADMIN | `page-title` ("Sistem ayarları") | `SystemSettingsE2ETest` |
| 6 | Yönetici Panosu | `/admin/dashboard` | ADMIN | `page-title` ("Pano") | `DashboardE2ETest` |
| 7 | Kullanıcılar | `/admin/users` | ADMIN, SUPER_ADMIN | `page-title` ("Kullanıcılar") | `UserManagementE2ETest` |
| 8 | Denetim kayıtları | `/admin/audit-logs` | ADMIN, SUPER_ADMIN | `page-title` ("Denetim kayıtları") | `UserManagementE2ETest` |
| 9 | Harici yükler | `/admin/munitions` | ADMIN, SUPER_ADMIN | `page-title` ("Harici yükler") | `InventoryE2ETest` |
| 10 | Uçak tipleri | `/admin/aircraft-types` | ADMIN, SUPER_ADMIN | `page-title` ("Uçak tipleri") | `InventoryE2ETest` |
| 11 | Üs / filo / uçak | `/admin/fleet` | ADMIN, SUPER_ADMIN | `page-title` ("Üs / filo / uçak") | `InventoryE2ETest` |
| 12 | Kısıtlı bölge tipleri | `/admin/zone-types` | ADMIN, SUPER_ADMIN | `page-title` ("Kısıtlı bölge tipleri") | `InventoryE2ETest` |
| 13 | Planlamacı Panosu | `/planner/dashboard` | PLANNER | `page-title` ("Pano") | `DashboardE2ETest` |
| 14 | Görev Listesi | `/planner/missions` | PLANNER | `page-title` ("Görevlerim") | `MissionListE2ETest` |
| 15 | Görev Çalışma Alanı | `/planner/missions/{id}` | PLANNER (kendi görevi) | `page-title` (görev adı) | `MissionWorkspaceE2ETest`, `MissionFlowE2ETest` |
| 16 | Pilot Panosu | `/pilot/dashboard` | PILOT | `page-title` ("Pano") | `DashboardE2ETest`, `MissionFlowE2ETest` |
| 17 | Pilot Görev Listesi | `/pilot/missions` | PILOT | `page-title` ("Görevlerim") | `MissionListE2ETest` |
| 18 | Pilot Görev Ekranı | `/pilot/missions/{id}` | PILOT (kendisine atanmış görev) | `page-title` (görev adı) | `MissionFlowE2ETest`, `MissionListE2ETest` |
| 19 | Profilim | `/profile` | Tüm roller | `page-title` ("Profilim") | `AccountE2ETest` |
| 20 | Bildirimler | `/notifications` | Tüm roller | `page-title` ("Bildirimler") | `AccountE2ETest`, `MissionFlowE2ETest` |
| 21 | Hesap geçmişi | `/planner/calculations` | PLANNER | `page-title` ("Hesap geçmişi") | `MissionFlowE2ETest` |
| 22 | Uçuş kartlarım | `/pilot/kneeboards` | PILOT | `page-title` ("Uçuş kartlarım") | `MissionFlowE2ETest` |

Toplam: **22 ekran**.

- Başlıklar büyük harfe **çevrilmez**; Selenium `getText()` metni tablodaki gibi döndürür ("Pano").
- Yalnızca ilk sözcük büyük harfle başlar ("Uçak tipleri"). Durum ve nokta tipi adları istisnadır ("Revizyon İstendi", "Görev Noktası").
- `/`, `/super-admin`, `/admin`, `/planner` ve `/pilot` ekran değildir: kullanıcıyı kendi panosuna yönlendirir.
- Rolü uymayan kullanıcı `/unauthorized` sayfasına, oturumsuz kullanıcı `/login` sayfasına yönlendirilir.
