# Arayüz İyileştirme Planı

Aşama 1 çıktısı: tasarım sistemi, bileşen kuralları, yerleşimler ve 20 ekranın sıralama denetimi. Bu aşamada kod değişmedi.

Denetim, kod okunarak ve ekranların 1440×900 görüntüleri incelenerek yapıldı. Görev Çalışma Alanı ve Pilot Görev Ekranı, geçici bir veritabanında oluşturulan üç örnek görevle görüntülendi; geliştirme veritabanına kayıt eklenmedi.

**Değişmeyecekler:** `data-testid`'ler, adresler, sayfa başlığı metinleri, backend, 3D hangar ve haritanın işlevi.

---

## Kararlar

Baki'nin kararı (Aşama 2'de uygulandı): **K1** diğer seçenek, başlıklar da cümle düzeninde · **K2** öneri · **K3** öneri · **K4** öneri, üç ek de eklendi. Planın "değişmeyecekler" satırındaki sayfa başlığı metinleri K1 gereği cümle düzenine geçti ("Uçak Tipleri" → "Uçak tipleri").

| # | Konu | Önerim | Diğer seçenek |
|---|---|---|---|
| K1 | Sayfa başlıkları bugün CSS ile büyük harfe çevriliyor; Selenium `getText()` "PANO" döndürüyor (`ekran-listesi.md`'de yazılı). | `page-title` büyük harf **kalsın**, diğer her şey (etiket, buton, sekme, tablo başlığı, rozet) cümle düzenine geçsin. | Başlık da cümle düzenine geçer; `getText()` "Pano" döner, `ekran-listesi.md` güncellenir. |
| K2 | "Revizyon İstendi" bugün kırmızı. Yeni dilde kırmızı yalnızca tehlike/hata. | Revizyon İstendi **amber**. İncelemede planlamacıda **nötr** (sıra pilotta), pilotta **amber** (sıra onda). | Bugünkü renkler kalır: İncelemede amber, Revizyon kırmızı. |
| K3 | Birimler tablo başlığına taşınınca `loadout-weight-{no}` gibi hücrelerin metni "190 lb" yerine "190" olur. `CLAUDE.md` "Sayı biçimi" ise birimi değerin yanında istiyor. | Tablolarda birim **başlıkta**, gösterge ve kartlarda değerin yanında. `CLAUDE.md`'ye bu ayrım eklenir. | Tablolarda da birim hücrede kalır. |
| K4 | Denetimde çıkan üç küçük davranış eklemesi (aşağıda **[ek]** işaretli): eskimiş hesap uyarısı, eksik gönderim koşulundan ilgili sekmeye geçiş, bildirimden göreve geçiş. | Üçü de eklensin; backend değişmez, yalnızca yeni testid gelir. | Yalnızca görünüm ve sıralama değişir. |

Buton metinleri de cümle düzenine geçeceği için `getText()` "KAYDET" yerine "Kaydet" döner. Projede henüz Selenium testi yok; bozulacak test bulunmuyor.

---

## a) Tasarım sistemi

**Fikir:** ekran bir kokpit göstergesi gibi okunur. Zemin sessizdir, renk yalnızca bir şey söylediğinde görünür. Dikkat çeken tek özel öğe **yakıt şeridi**dir (bkz. b); geri kalan her şey sadedir.

### Renkler

Yedi adlandırılmış renk:

| Ad (Tailwind) | Hex | Anlamı | Kullanım |
|---|---|---|---|
| `fg` | `#e8eef4` | Ana metin | Metin, sayfa başlığı, nötr sayılar |
| `muted` | `#9fb0c0` | İkincil metin | Etiket, yardım metni, zaman |
| `ok` | `#4ade80` | Normal / geçerli | UYGUN, canlı göstergeler, Aktif, Onaylandı |
| `warn` | `#ffb224` | Dikkat | Uyarı, sınıra yaklaşan değer, kaydedilmemiş değişiklik |
| `danger` | `#ff6b61` | Tehlike / hata | UYGUN DEĞİL, silme, hata mesajı |
| `action` | `#38d6f5` | Etkileşimli | Birincil buton, bağlantı, aktif menü, odak halkası, seçili satır |
| `route` | `#ff5cf4` | Aktif rota | Yalnızca haritadaki hesaplanmış rota ve gösterge açıklaması |

Zemin ve çizgi tonları:

| Ad | Hex | Kullanım |
|---|---|---|
| `bg` | `#10161d` | Sayfa zemini |
| `panel` | `#18212b` | Panel, menü, üst çubuk |
| `inset` | `#222e3a` | Panel içi vurgulu alan: gösterge kutusu, tablo başlığı, satır üzerine gelme |
| `line` | `#33424f` | Ayırıcı çizgi, panel kenarı (bilgi taşımaz) |
| `control` | `#6b7f92` | Girdi ve ikincil buton kenarı |

Hesaplanan kontrast oranları (metin için AA sınırı 4,5; kontrol kenarı için 3,0):

| Renk | `bg` | `panel` | `inset` |
|---|---:|---:|---:|
| `fg` | 15,56 | 13,91 | 11,82 |
| `muted` | 8,18 | 7,31 | 6,21 |
| `ok` | 10,44 | 9,33 | 7,93 |
| `warn` | 10,09 | 9,02 | 7,66 |
| `danger` | 6,52 | 5,83 | 4,95 |
| `action` | 10,48 | 9,37 | 7,96 |
| `route` | 7,01 | 6,26 | 5,32 |
| `control` (kenar) | 4,40 | 3,93 | 3,34 |

- Dolu butonlarda metin `bg` rengidir: cyan üzerinde 10,48, kırmızı üzerinde 6,52.
- Renk hiçbir yerde tek başına anlam taşımaz; yanında metin veya ikon bulunur.
- Mevcut `accent` (fosforlu yeşil) kalkar. Bugün hem "geçerli değer" hem "tıklanabilir" anlamına geldiği için 59 satırın her biri `ok`, `action` veya `fg` olarak ayrılacak.
- REQ-VIS-03 korunur: koyu tema, yeşil kritik değer 9,33 kontrast, UYGUN DEĞİL kırmızı.

### Yazı

**Barlow** (gövde) ve **Barlow Semi Condensed** (başlık, etiket, tablo, sayı). Aynı ailenin iki genişliği; yol ve araç işaretlemesinden gelir. Paketler: `@fontsource/barlow`, `@fontsource/barlow-semi-condensed`.

Font dosyaları üzerinde kontrol edildi:

| Aday | Türkçe karakterler | Eşit genişlikte rakam | Sonuç |
|---|---|---|---|
| Barlow / Semi Condensed | Tam | Var (`tnum`) | **Seçildi** |
| B612 (Airbus kokpit fontu) | ğ, ş, ı, İ **yok** | Var | Elendi |
| Saira Semi Condensed | Tam | **Yok** | Elendi |

Eşit genişlikte rakam olduğu için monospace fonta gerek kalmıyor; `font-mono` yerine `tabular-nums` kullanan tek bir sayı sınıfı gelir. Barlow'da "→" yoktur; `audit-log-change-{id}` içindeki ok metni korunur, sistem fontuyla çizilir.

| Kademe | Boyut / satır | Ağırlık | Kullanım |
|---|---|---|---|
| Gösterge | 40 / 44 | 600 | BINGO, JOKER, hesap kararı |
| Değer | 22 / 28 | 600 | Kart ve gösterge değerleri |
| Başlık | 26 / 32 | 600 | Sayfa başlığı |
| Alt başlık | 17 / 24 | 600 | Panel başlığı |
| Gövde | 15 / 22 | 400 | Metin, tablo, girdi |
| Küçük | 13 / 18 | 500 | Etiket, yardım, zaman |

13 px'in altında metin yoktur (bugün 11 px kullanılıyor). Harf aralığı açılmaz.

### Boşluk, köşe, derinlik, hareket

- **Boşluk:** 4 / 8 / 12 / 16 / 24 / 32. Panel içi 16, paneller arası 16, bölümler arası 24, sayfa kenarı 24.
- **Köşe:** panel ve harita 2 px, girdi ve buton 4 px, rozet tam yuvarlak, pencere 6 px. Kutu ne kadar "tutulabilir" ise köşe o kadar yumuşak.
- **Derinlik:** gölge yok; zemin tonu ve 1 px kenarlık. Pencere arkasında karartma.
- **Hareket:** yalnızca kullanıcı eylemine cevap (pencere ve bölüm açılması, 120–160 ms). Sayfa yüklemede animasyon yok. `prefers-reduced-motion` açıkken hepsi kapanır; koddaki `scrollIntoView` yumuşak kaydırması da buna uyar.
- **Odak:** 2 px cyan halka, 2 px boşluk; yalnızca klavye odağında (`:focus-visible`). Girdilerde her odakta.

---

## b) Bileşen kuralları

**Button** — dört tür, üç boyut. Bir görünümde tek birincil buton bulunur.

| Tür | Görünüm | Örnek |
|---|---|---|
| Birincil | Dolu cyan | Kaydet, Hesapla, Onayla, Yeni görev |
| İkincil | `control` kenarlı | Düzenle, İptal, Askıya al, Revizyon talep et |
| Tehlike | Kırmızı kenar ve metin; onay penceresinde dolu | Sil, Temizle |
| Sessiz | Kenarsız | Tümünü gör, satır ikonları |

- Boyut: 36 px (varsayılan), 40 px (sayfa ana eylemi), 48 px (pilot ekranı).
- Pasif: soluk metin, `inset` zemin; opaklık düşürülmez, metin okunur kalır. Neden pasif olduğu biliniyorsa `title` ile yazılır.
- Askıya alma geri alınabilir olduğu için ayrı "uyarı butonu" türü kalkar.

**FormField** — sırasıyla etiket (üstte), girdi, altında **tek satır** (hata varsa hata, yoksa yardım metni). Birim girdinin sağında sabit yazılır. Yer tutucu metin yalnızca örnek gösterir; kurallar ("6–10 haneli") yardım metnine taşınır, çünkü yazmaya başlayınca kayboluyor. Hata `aria-describedby` ve `aria-invalid` ile bağlanır.

**DataTable** — başlık `inset` zeminde; sayılar ve başlıkları sağa yaslı; birim başlıkta; satır yüksekliği 44 px; üzerine gelince `inset`; seçili satırda cyan sol çizgi. Son sütun eylemler. Tıklanan satıra klavyeyle de ulaşılır (Tab + Enter); bugün yalnızca fareyle açılıyor.

**PageHeader** — solda konum bilgisi (ör. "Envanter") ve başlık, sağda ana eylemler. Bugün ekleme butonu başlığın altında ayrı bir satır kaplıyor.

**EmptyState** — ne yapılacağını söyleyen tek cümle ve eylem butonu. Buton, sayfanın ekleme butonuyla aynı işi yapar; testid çakışmasın diye kendi testid'ini (`{kaynak}-empty-action`) alır. `{kaynak}-empty` hücresi yerinde kalır.

**Yükleniyor** — "Yükleniyor…" metni ve sabit yükseklikte iskelet satırlar; içerik gelince sayfa zıplamaz.

**StatusBadge** — ikon + metin, yuvarlak, renkli %12 zemin. **Panel** — başlık solda, varsa eylem sağda.

**Yakıt şeridi (tek özel öğe)** — 0'dan iç yakıt kapasitesine uzanan ölçekli çubuk. Gerekli yakıt dolgu, BINGO ve JOKER ise etiketli çentik olarak aynı ölçekte görünür. Bugün dört ayrı kutuda duran sayıların birbirine göre yerini gösterir. Hesap sekmesinde ve pilot ekranında kullanılır. Değerler her zaman metin olarak da yazılır; `calc-fuel-bar` ve `data-level` korunur.

```
0            BINGO      JOKER  GEREKLİ                          KAPASİTE
|█████████████▼██████████▼█████|·································|
             1.254      2.254  2.528                             7.000 lb
```

**Yapı:** renk ve yazı `index.css` `@theme` içinde; bileşenler `components/ui/` altında. Harita ve hangar renkleri JS'te gerekli olduğundan tek bir `theme.ts` dosyasından okunur. Sayfalarda hex değer kalmaz.

---

## c) Yerleşimler

Sayfa içeriği en fazla 1760 px. Kırılımlar: 1280 (en dar), 1440 (iki/üç sütun). Menü 224 px.

### Uygulama iskeleti ve menü

```
┌ CAS-FMS ─────────────────────────── [zil 2]  Yzb. Ad Soyad  [Çıkış] ┐
├───────────────┬─────────────────────────────────────────────────────┤
│ Genel         │ Envanter                                            │
│ ▌▣ Pano       │ HARİCİ YÜKLER                      [+ Harici yük]   │
│ Kullanıcı yön.│ ─────────────────────────────────────────────────── │
│  ◉ Kullanıcılar│                                                    │
│ Envanter      │  içerik                                             │
│  ◈ Harici Yükler                                                    │
│  ...          │                                                     │
│ Kayıtlar      │                                                     │
│  ≡ Denetim K. │                                                     │
└───────────────┴─────────────────────────────────────────────────────┘
```

Planlamacı ve pilotun menüsünde iki öğe var; bölüm başlığı konmaz.

### Pano

```
Yönetici                                  Planlamacı
┌ Uyumlu yükü  ┬ Tip ┬ Uçak ┬ Yük ┬ Bölge┐ ┌ Revizyon ┬ Taslak ┬ İncele. ┬ Onaylı ┐
│ olmayan ist. │  3  │  6   │  8  │  4   │ ├──────────┴────────┼─────────┴────────┤
├──────────────┴─────┴──────┴─────┴──────┤ │ Revizyon bekleyen │ Son hesaplar     │
│ Son denetim kayıtları (tam genişlik)   │ │ görevler + not    │                  │
└────────────────────────────────────────┘ └───────────────────┴──────────────────┘

Süper Yönetici                            Pilot
┌ Bakım modu ┬ Sistem duyurusu ──────────┐ ┌ İnceleme bekleyen ──────┬ Bekleyen │ Onaylı ┐
├────────────┴─┬──────────────────────────┤ │ görevler                ├──────────┴────────┤
│ Kullanıcılar │ Son denetim kayıtları    │ │ (büyük satırlar)        │ Son onaylanan:    │
│ 4 rol, 2×2   │                          │ │                         │ BINGO / JOKER     │
└──────────────┴──────────────────────────┘ └─────────────────────────┴───────────────────┘
```

### Liste

```
Çok sütunlu (kullanıcı, yük, uçak tipi)    Az sütunlu (bölge tipi)
┌ başlık ───────────────────── [+ Ekle] ┐  ┌ başlık ───────────────── [+ Ekle] ┐
│ tablo, tam genişlik                   │  │ tablo (en çok 720)  │ Yarıçap      │
│                                       │  │                     │ karşılaştır- │
├ seçili kaydın ayrıntısı ──────────────┤  │                     │ ması (halka) │
│ (uçak tipi → istasyonlar)             │  │                     │              │
└───────────────────────────────────────┘  └─────────────────────┴──────────────┘
```

Yarıçap karşılaştırması, listedeki tiplerin yarıçaplarını aynı ölçekte iç içe halkalarla gösterir; yalnızca görseldir, değerler tablodadır. Uçak tiplerinde liste ve ayrıntı ≥1760 px'te yan yana gelir; 1440'ta yedi sayısal sütun yarım genişliğe sığmıyor.

### Form ve ayar

```
┌ Profilim ─────────────────────────────┐   Pencere formu (2 sütun)
│ Bilgilerim      │ Parola değiştir     │   ┌ Harici yük ekle ──────────┐
│ sicil, rütbe,   │ mevcut parola       │   │ Ad            Kategori    │
│ ad, rol         │ yeni / tekrar       │   │ Ağırlık [lb]  Drag index  │
│                 │ [Parolayı değiştir] │   │ 3D model dosyası          │
└─────────────────┴─────────────────────┘   ├──────── [İptal] [Kaydet] ─┤
Sistem Ayarları aynı düzende: duyuru │ bakım└───────────────────────────┘
```

### Görev çalışma alanı

```
Yükleme                                      Hesap
┌ İstasyonlar ─────┬ Drag │ Ağırlık │ Akış ┐ ┌ UYGUN  gerekçeler        [Hesapla] ┐
│ no  yük  azami   ├ ağırlık / MTOW ───────┤ ├ yakıt şeridi ──────────────────────┤
│ 1   AIM-9        │                       │ ├ Yakıt ─────────┬ Uçak ve rota ─────┤
│ 2   AIM-9        │     3D hangar         │ │ bingo, joker,  │ ağırlık, drag,    │
│ ...              │                       │ │ gerekli, sefer │ akış, hız, rota   │
├ uyarılar ── [Kaydet] ────────────────────┤ ├ Hava durumu ───┴ Hesap geçmişi ────┤
└──────────────────────────────────────────┘ └────────────────────────────────────┘

Rota                                         Gönder
┌ uyarılar ────────┬ [Gezin][Nokta][Bölge] ┐ ┌ Gönderim koşulları ┬ İnceleme ──────┐
│ Rota noktaları   │                       │ │ ✓ ...              │ geçmişi        │
│ Kısıtlı bölgeler │        harita         │ │ ✗ ...  Hesap'a git │                │
├ ───── [Kaydet] ──┴───────────────────────┤ │     [Pilota gönder]│                │
└──────────────────────────────────────────┘ └────────────────────┴────────────────┘
```

Genel sekmesinde sol tarafta form, sağda görev özeti (uçak tipi, dolu istasyon sayısı, rota noktası sayısı, son hesap) bulunur.

### Pilot görev ekranı

```
┌ Görevlerim / DOĞU DEVRİYESİ  (İncelemede)     uçak · planlamacı · bekleme ┐
├ UYGUN │ BINGO 1.254 lb │ JOKER 2.254 lb │ gerekli │ kapasite ─────────────┤
│ yakıt şeridi · hava durumu uyarısı (varsa)                                │
├ harita ─────────────────────────────┬ Rota ──────────────────────────────┤
│                                     ├ Kısıtlı bölgeler ──────────────────┤
│                                     ├ Yükleme ───────────────────────────┤
├ Hava durumu ────────────────────────┼ İnceleme geçmişi ──────────────────┤
├ Yükleme görünümü (3D, kapalı) ──────┴────────────────────────────────────┤
╞ Kararınız:                    [Revizyon talep et]  [Onayla] ═ sabit çubuk ╡
└───────────────────────────────────────────────────────────────────────────┘
```

Sabit çubuk sayfa akışının son öğesidir. İçeriği örtmemesi ve Selenium'da "element click intercepted" hatasına yol açmaması için sayfaya çubuk yüksekliği kadar kaydırma payı verilir. Onaylanan görevde aynı çubukta "Uçuş kartını indir" bulunur; gerekçe alanı da çubukta açılır.

### Giriş

```
┌───────────────────────────┬──────────────────────────────┐
│  CAS-FMS                  │                              │
│  Taktik Görev Planlama…   │   mesafe halkaları ve        │
│  Sicil no  [__________]   │   örnek rota (sabit çizim)   │
│  Parola    [__________]   │                              │
│  [        Giriş        ]  │                              │
│  ● Sunucu çevrimiçi       │                              │
└───────────────────────────┴──────────────────────────────┘
```

Sağdaki çizim uygulamanın konusunu (muharebe yarıçapı) anlatır; veri değildir ve ekran okuyucudan gizlenir.

---

## d) Sıralama denetimi

### Menü

| Rol | Bulgu | Düzeltme |
|---|---|---|
| Yönetici | Denetim Kayıtları üçüncü sırada, kullanıcı ile envanter arasında. Bölüm yok. | **Genel:** Pano · **Kullanıcı yönetimi:** Kullanıcılar · **Envanter:** Harici Yükler, Uçak Tipleri, Üs / Filo / Uçak, Kısıtlı Bölge Tipleri · **Kayıtlar:** Denetim Kayıtları |
| Süper Yönetici | Yönetici Hesapları, Kullanıcılar'dan altı satır uzakta. | Yukarıdakine ek: Yönetici Hesapları Kullanıcılar'ın altına; **Sistem:** Sistem Ayarları en sona. |
| Planlamacı, Pilot | Uygun. | — |

Envanter sırası veri bağımlılığını izler: istasyon uyumluluğu için önce harici yük, uçak için önce tip gerekir.

### Ekranlar

| # | Ekran | Sorun | Düzeltme |
|---:|---|---|---|
| 1 | Giriş | Sıra uygun. Form ekranın %27'si kadar, gerisi boş. | İki sütunlu yerleşim. |
| 2 | Yetkisiz Erişim | Uygun. | — |
| 3 | Süper Yönetici Panosu | Eyleme dönük kartlar (bakım modu, duyuru) ikinci satırda. Kullanıcı sayıları yeşil, oysa durum bildirmiyor. Askıdaki hesap sayısı kırmızı, oysa hata değil. | Sistem durumu sol üste; sayılar nötr; askıda sayısı amber. |
| 4 | Yönetici Hesapları | 7 ile aynı bileşen, aynı bulgular. | 7 ile aynı. |
| 5 | Sistem Ayarları | Sıra uygun. Sağ üçte bir boş. | Duyuru ve bakım yan yana. |
| 6 | Yönetici Panosu | Uyarı üretebilen tek kart (uyumlu yükü olmayan istasyon) en sonda, ikinci satırda tek başına. | İlk sıraya; beş kart tek satırda. |
| 7 | Kullanıcılar | Tabloda Rütbe → Ad soyad, formda Ad soyad → Rütbe. "Kaydet" her satırda pasif duruyor. "Etkinleştir" ve "Askıya al" farklı genişlikte, sütun kayıyor. Etkinleştirme onayı kırmızı. | Formda da Rütbe önce. Pasif Kaydet sessiz görünür, rol değişince birincil olur. Butonlar eşit genişlikte. Etkinleştirme onayı birincil. |
| 8 | Denetim Kayıtları | Uygun (zaman, kim, işlem, hedef, değişiklik). | — |
| 9 | Harici Yükler | Sıra uygun. Sayılarda binlik ayraç yok ("2000"). | tr-TR sayı biçimi. |
| 10 | Uçak Tipleri | Sütun ve form sırası uygun. Sayılarda binlik ayraç yok ("19000"). İstasyonları açmanın tek yolu satıra fareyle tıklamak, ipucu soluk bir satır. | tr-TR biçimi; klavyeyle seçim; ipucu boş durum paneline dönüşür. |
| 11 | Üs / Filo / Uçak | Sekme sırası uygun (uçak filoya, filo üsse bağlı). Koordinatların ondalık sayısı değişken, hizalanmıyor. | 4 ondalık. |
| 12 | Kısıtlı Bölge Tipleri | İki sütun 1168 px'e yayılmış; ad ile yarıçap arası çok uzak. | Dar tablo, yanında yarıçap karşılaştırması. |
| 13 | Planlamacı Panosu | Eylem bekleyen "Revizyon İstendi" üçüncü kart. "0 Onaylandı" yeşil. | Revizyon, Taslak, İncelemede, Onaylandı sırası; sıfır değerler nötr. |
| 14 | Görev Listesi | Sütun sırası uygun. Satır yalnızca fareyle açılıyor. | Klavye erişimi. |
| 15 | Görev Çalışma Alanı | Sekme sırası uygun: Genel → Yükleme → Rota → Hesap → Gönder. Sekme içleri aşağıda. | — |
| 16 | Pilot Panosu | Bekleyen görev listesi, aynı bilgiyi veren sayaç kartının altında. | Liste sol üste, sayaçlar sağa. |
| 17 | Pilot Görev Listesi | Oluşturma tarihine göre sıralı; onaylanmış görev bekleyenin üstüne çıkabilir. Kartta karar bilgisi yok, oysa veri zaten yükleniyor. | İncelemede olanlar önce; karta uygunluk ve BINGO. |
| 18 | Pilot Görev Ekranı | Aşağıda. | — |
| 19 | Profilim | Sıra uygun. Tek sütun, sağ taraf boş. Parola kuralı etiketin içinde. | İki sütun; kural yardım metnine. |
| 20 | Bildirimler | Sıra uygun. Sağ üçte bir boş. Bildirim ilgili göreve götürmüyor, oysa `missionId` geliyor. | Tam genişlik; "Tümünü okundu yap" başlık bandına. **[ek]** Göreve git bağlantısı. Satıra tıklayınca okundu yapma davranışı aynı kalır. |

### 15 — Görev Çalışma Alanı, sekme sekme

| Sekme | Sorun | Düzeltme |
|---|---|---|
| Genel | Uçak ve pilot (iki atama) çapraz duruyor. İkisi de "isteğe bağlı" yazıyor, ama gönderim için gerekli. | 1. satır görev adı, bekleme süresi; 2. satır uçak, pilot. Yardım metni: "Pilota göndermek için gerekir". |
| Yükleme | 3D hangar 857 px'ten başlıyor; 900 px ekranda yükü seçerken görünmüyor. Yakıt akışı değeri iki satıra bölünüyor. Göstergenin altı boş. | Hangar, göstergelerin altına, tablonun yanına. |
| Rota | Tip kutuları okunmuyor ("Giriş", "Göre", "SA-8 (6 N"). "Üs ekle" bir satırın tamamını kaplıyor (`w-auto`, `w-full`'a yeniliyor). Uyarılar iki tablonun altında. | Koordinat sütunları dar, satır eylemleri ikon; tip tam okunur. Uyarılar en üste, Kaydet sabit alt çubuğa. |
| Hesap | BINGO ve JOKER on eşit kutunun son ikisi. "Standart atmosfer" uyarısı sayfanın dibinde. Görev sonradan değişse de eski sonuç yeşil UYGUN görünüyor; bunu yalnızca Gönder sekmesi söylüyor. | Karar → uyarılar → yakıt şeridi → yakıt değerleri → uçak ve rota → hava. **[ek]** Hesap eskiyse amber "Görev değişti, yeniden hesaplayın". |
| Gönder | Koşul sırası uygun. Eksik koşul nereye gidileceğini söylemiyor. | **[ek]** Eksik koşulun yanında ilgili sekmeye geçiş. |

Rota sekmesinde Geri Al ve Temizle hem tabloda hem haritada var. İkisinin de testid'i belgede yazılı olduğundan ikisi de kalır; haritadakiler ikon butona dönüşür.

### 18 — Pilot Görev Ekranı

| Sorun | Düzeltme |
|---|---|
| Karar butonları 1060 px'te; rota (1248), kısıtlı bölgeler (1510), hava durumu (1731) ve geçmiş (1886) onlardan **sonra** geliyor. Pilot görmeden onaylayabiliyor. | Sayfa altında sabit eylem çubuğu. |
| UYGUN / UYGUN DEĞİL, kutunun altında küçük metin. | İlk satırda, BINGO'nun solunda. |
| Hava durumu uyarıları sayfanın sonuna yakın. | Yakıt eşiklerinin hemen altına. |
| Bekleme süresi hiç gösterilmiyor, oysa sefer yakıtını belirliyor (REQ-CALC-06). | Başlık bilgisine eklenir. |
| Harita ekran yüksekliğinin %70'i ve tam genişlik; tablolar aşağıda kalıyor. | Harita solda, tablolar yanında. |

---

## Harita ve hangar renkleri

| Öğe | Bugün | Yeni |
|---|---|---|
| Hesaplanmış rota | Yeşil | Macenta, 4 px |
| Eskimiş rota | Gri | Gri, uyarı metni amber (aynı) |
| Planlanan rota | Beyaz kesik çizgi | Aynı |
| Kısıtlı bölge | Kırmızı, %18 dolgu | Kırmızı (`danger`) yarı saydam dolgu |
| Güvenlik payı (+2 NM) | Kırmızı kesik çizgi | Amber kesik çizgi |
| Rota noktaları | Beyaz kare, amber üçgen, yeşil baklava | Aynı şekiller, hepsi beyaz; tipi şekil ve numara anlatır |
| Hangarda seçili istasyon | Yeşil | Cyan |

---

## Aşama 2 iş sırası

1. Testid listesinin başlangıç kopyası (kaynak koddan).
2. Paketler: `lucide-react`, `@fontsource/barlow`, `@fontsource/barlow-semi-condensed`. Tema ve `theme.ts`.
3. Ortak bileşenler, iskelet ve menü.
4. Yönetici ekranları, planlamacı ekranları, pilot ekranları, ortak sayfalar.
5. Harita ve hangar renkleri.
6. Belgeler: `CLAUDE.md` "Tema" ve "Sayı biçimi", `testid-listesi.md`'ye yeni eklenenler.
7. `npm run build`, `mvnw.cmd verify`, testid karşılaştırması, altı ekranın önce/sonra görüntüleri; 1280, 1440 ve 1920 px'te taşma kontrolü.

**Kapsam dışı bırakılanlar:** pano kartlarının filtreli liste açması ve rol değişikliğine onay penceresi. İkisi de yararlı, ama Selenium akışını veya sayfa davranışını değiştirir.
