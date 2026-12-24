# Ekran Listesi

Uygulamadaki tüm ekranlar. Selenium aşamasında "her sayfaya en az bir test" kontrolü bu listeyle yapılır.
Sekmeler (ör. görev çalışma alanındaki Genel / Yükleme / Rota / Hesap / Gönder) ve açılır pencereler ayrı ekran sayılmaz.

| # | Ekran adı | Adres (route) | Erişen roller | Sayfa başlığı `data-testid` |
|---:|---|---|---|---|
| 1 | Giriş | `/login` | Herkes (oturumsuz) | yok; form `login-submit` ile tanınır |
| 2 | Yetkisiz Erişim | `/unauthorized` | Tüm roller | `page-title` ("Yetkisiz Erişim") |
| 3 | Süper Yönetici Panosu | `/super-admin/dashboard` | SUPER_ADMIN | `page-title` ("Pano") |
| 4 | Yönetici Hesapları | `/super-admin/admins` | SUPER_ADMIN | `page-title` ("Yönetici Hesapları") |
| 5 | Sistem Ayarları | `/super-admin/settings` | SUPER_ADMIN | `page-title` ("Sistem Ayarları") |
| 6 | Yönetici Panosu | `/admin/dashboard` | ADMIN | `page-title` ("Pano") |
| 7 | Kullanıcılar | `/admin/users` | ADMIN, SUPER_ADMIN | `page-title` ("Kullanıcılar") |
| 8 | Denetim Kayıtları | `/admin/audit-logs` | ADMIN, SUPER_ADMIN | `page-title` ("Denetim Kayıtları") |
| 9 | Harici Yükler | `/admin/munitions` | ADMIN, SUPER_ADMIN | `page-title` ("Harici Yükler") |
| 10 | Uçak Tipleri | `/admin/aircraft-types` | ADMIN, SUPER_ADMIN | `page-title` ("Uçak Tipleri") |
| 11 | Üs / Filo / Uçak | `/admin/fleet` | ADMIN, SUPER_ADMIN | `page-title` ("Üs / Filo / Uçak") |
| 12 | Kısıtlı Bölge Tipleri | `/admin/zone-types` | ADMIN, SUPER_ADMIN | `page-title` ("Kısıtlı Bölge Tipleri") |
| 13 | Planlamacı Panosu | `/planner/dashboard` | PLANNER | `page-title` ("Pano") |
| 14 | Görev Listesi | `/planner/missions` | PLANNER | `page-title` ("Görevlerim") |
| 15 | Görev Çalışma Alanı | `/planner/missions/{id}` | PLANNER (kendi görevi) | `page-title` (görev adı) |
| 16 | Pilot Panosu | `/pilot/dashboard` | PILOT | `page-title` ("Pano") |
| 17 | Pilot Görev Listesi | `/pilot/missions` | PILOT | `page-title` ("Görevlerim") |
| 18 | Pilot Görev Ekranı | `/pilot/missions/{id}` | PILOT (kendisine atanmış görev) | `page-title` (görev adı) |
| 19 | Profilim | `/profile` | Tüm roller | `page-title` ("Profilim") |
| 20 | Bildirimler | `/notifications` | Tüm roller | `page-title` ("Bildirimler") |

Toplam: **20 ekran**.

- Başlıklar CSS ile büyük harfe çevrilir; Selenium `getText()` büyük harfli metni döndürür ("PANO").
- `/`, `/super-admin`, `/admin`, `/planner` ve `/pilot` ekran değildir: kullanıcıyı kendi panosuna yönlendirir.
- Rolü uymayan kullanıcı `/unauthorized` sayfasına, oturumsuz kullanıcı `/login` sayfasına yönlendirilir.
