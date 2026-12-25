# Ekran Listesi

Uygulamadaki tüm ekranlar. Selenium aşamasında "her sayfaya en az bir test" kontrolü bu listeyle yapılır.
Sekmeler (ör. görev çalışma alanındaki Genel / Yükleme / Rota / Hesap / Gönder) ve açılır pencereler ayrı ekran sayılmaz.

| # | Ekran adı | Adres (route) | Erişen roller | Sayfa başlığı `data-testid` |
|---:|---|---|---|---|
| 1 | Giriş | `/login` | Herkes (oturumsuz) | yok; form `login-submit` ile tanınır |
| 2 | Yetkisiz erişim | `/unauthorized` | Tüm roller | `page-title` ("Yetkisiz erişim") |
| 3 | Süper Yönetici Panosu | `/super-admin/dashboard` | SUPER_ADMIN | `page-title` ("Pano") |
| 4 | Yönetici hesapları | `/super-admin/admins` | SUPER_ADMIN | `page-title` ("Yönetici hesapları") |
| 5 | Sistem ayarları | `/super-admin/settings` | SUPER_ADMIN | `page-title` ("Sistem ayarları") |
| 6 | Yönetici Panosu | `/admin/dashboard` | ADMIN | `page-title` ("Pano") |
| 7 | Kullanıcılar | `/admin/users` | ADMIN, SUPER_ADMIN | `page-title` ("Kullanıcılar") |
| 8 | Denetim kayıtları | `/admin/audit-logs` | ADMIN, SUPER_ADMIN | `page-title` ("Denetim kayıtları") |
| 9 | Harici yükler | `/admin/munitions` | ADMIN, SUPER_ADMIN | `page-title` ("Harici yükler") |
| 10 | Uçak tipleri | `/admin/aircraft-types` | ADMIN, SUPER_ADMIN | `page-title` ("Uçak tipleri") |
| 11 | Üs / filo / uçak | `/admin/fleet` | ADMIN, SUPER_ADMIN | `page-title` ("Üs / filo / uçak") |
| 12 | Kısıtlı bölge tipleri | `/admin/zone-types` | ADMIN, SUPER_ADMIN | `page-title` ("Kısıtlı bölge tipleri") |
| 13 | Planlamacı Panosu | `/planner/dashboard` | PLANNER | `page-title` ("Pano") |
| 14 | Görev Listesi | `/planner/missions` | PLANNER | `page-title` ("Görevlerim") |
| 15 | Görev Çalışma Alanı | `/planner/missions/{id}` | PLANNER (kendi görevi) | `page-title` (görev adı) |
| 16 | Pilot Panosu | `/pilot/dashboard` | PILOT | `page-title` ("Pano") |
| 17 | Pilot Görev Listesi | `/pilot/missions` | PILOT | `page-title` ("Görevlerim") |
| 18 | Pilot Görev Ekranı | `/pilot/missions/{id}` | PILOT (kendisine atanmış görev) | `page-title` (görev adı) |
| 19 | Profilim | `/profile` | Tüm roller | `page-title` ("Profilim") |
| 20 | Bildirimler | `/notifications` | Tüm roller | `page-title` ("Bildirimler") |
| 21 | Hesap geçmişi | `/planner/calculations` | PLANNER | `page-title` ("Hesap geçmişi") |
| 22 | Uçuş kartlarım | `/pilot/kneeboards` | PILOT | `page-title` ("Uçuş kartlarım") |

Toplam: **22 ekran**.

- Başlıklar büyük harfe **çevrilmez**; Selenium `getText()` metni tablodaki gibi döndürür ("Pano").
- Yalnızca ilk sözcük büyük harfle başlar ("Uçak tipleri"). Durum ve nokta tipi adları istisnadır ("Revizyon İstendi", "Görev Noktası").
- `/`, `/super-admin`, `/admin`, `/planner` ve `/pilot` ekran değildir: kullanıcıyı kendi panosuna yönlendirir.
- Rolü uymayan kullanıcı `/unauthorized` sayfasına, oturumsuz kullanıcı `/login` sayfasına yönlendirilir.
