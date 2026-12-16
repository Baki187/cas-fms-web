# CAS-FMS Web Prototipi — Gereksinim Listesi

> Kaynak belgeler: `docs/kaynak/` altındaki Vizyon ve Kapsam Belgesi, Kullanıcı Gereksinim Belgesi ve SRS 3. Kısım.
> Bu liste, o belgelerin **prototip kapsamına indirilmiş** hâlidir. Her test, doğruladığı gereksinimin numarasını taşır (örn. `@Tag("REQ-CALC-03")`).
> Etiketler: **[P]** prototipte var · **[S]** sadeleştirilmiş hâliyle var · **[D]** kapsam dışı

---

## 1. Kimlik Doğrulama ve Kullanıcı Yönetimi (AUTH, USER)

| ID | Gereksinim | Kabul kriteri |
|---|---|---|
| REQ-AUTH-01 [P] | Kullanıcı askeri sicil numarası ve parola ile giriş yapar. | Sicil no 6–10 haneli rakamdan oluşur. Doğru bilgiyle giriş başarılı; yanlış bilgide "Sicil numarası veya parola hatalı" mesajı. |
| REQ-AUTH-02 [P] | Askıya alınmış kullanıcı giriş yapamaz. | Doğru parolayla bile giriş reddedilir; mesaj: "Hesap askıya alınmış". |
| REQ-AUTH-03 [P] | Üç rol vardır: PLANNER (Görev Planlama Subayı), PILOT (Pilot/Silah Sistem Subayı), ADMIN (Taktik Sistem Yöneticisi). Her rol yalnızca kendi ekranlarına ve API uçlarına erişir. | Yetkisiz uç çağrısı 403 döner; yetkisiz sayfa erişimi giriş/yetkisiz sayfasına yönlendirir. |
| REQ-AUTH-04 [P] | Parolalar BCrypt ile hash'lenerek saklanır. | Veritabanında düz metin parola bulunmaz. |
| REQ-USER-01 [P] | ADMIN yeni kullanıcı ekler. | Sicil no benzersizdir; tekrarında hata. Parola en az 8 karakter. |
| REQ-USER-02 [P] | ADMIN kullanıcının rolünü değiştirir. | Her rol değişikliği `AuditLog`'a (kim, kimin, eski rol, yeni rol, zaman) yazılır. |
| REQ-USER-03 [P] | ADMIN kullanıcıyı askıya alır / yeniden etkinleştirir. | ADMIN kendi hesabını askıya alamaz. İşlem `AuditLog`'a yazılır. |

## 2. Envanter Yönetimi — ADMIN (INV)

| ID | Gereksinim | Kabul kriteri |
|---|---|---|
| REQ-INV-01 [P] | ADMIN mühimmat ekler/günceller/siler: ad, kategori (BOMB, POD, COUNTERMEASURE, OTHER), ağırlık (lbs), drag index, 3D model adı. | Ağırlık > 0, drag index ≥ 0. Ad benzersiz. Bir görevde kullanılan mühimmat silinemez. |
| REQ-INV-02 [P] | ADMIN mühimmatın hangi istasyonlara takılabileceğini (uyumluluk) tanımlar. | Değişiklik, planlamacının seçim listesine anında yansır. |
| REQ-INV-03 [P] | ADMIN uçak tipi performans verisini girer: boş ağırlık, azami kalkış ağırlığı (MTOW), iç yakıt kapasitesi, taban yakıt akışı (lb/saat), seyir hızı (knot). | Tüm değerler > 0; MTOW > boş ağırlık. |
| REQ-INV-04 [P] | Her uçak tipinin istasyonları (hardpoint) vardır: istasyon no, azami yük (lbs), 3D konum (x, y, z). | Aynı uçak tipinde istasyon no benzersiz. |
| REQ-INV-05 [P] | ADMIN üs, filo ve uçak (kuyruk no) kayıtlarını yönetir. Uçak bir filoya, filo bir üsse bağlıdır. | Kuyruk no benzersiz. |
| REQ-INV-06 [P] | ADMIN SAM tehdit tipi kütüphanesini yönetir: sistem adı, angajman yarıçapı (NM). | Yarıçap > 0. |

> Tüm uçak, mühimmat ve tehdit verileri **kurgusaldır**. Tip adları gerçek envanterden alınır, sayısal değerler yuvarlak ve uydurmadır.

## 3. Görev Planlama — PLANNER (MSN)

| ID | Gereksinim | Kabul kriteri |
|---|---|---|
| REQ-MSN-01 [P] | Planlamacı görev oluşturur, listeler, günceller, siler (CRUD). | Yalnızca TASLAK veya REVİZYON durumundaki görev güncellenebilir/silinebilir. |
| REQ-MSN-02 [P] | Planlamacı göreve uçak (kuyruk no) ve pilot atar. | Pilot rolü PILOT olmalı ve askıda olmamalı. |
| REQ-MSN-03 [P] | Planlamacı istasyonlara mühimmat yükler (loadout). | Uyumsuz mühimmat seçilemez. İstasyona yüklenen ağırlık, istasyonun azami yükünü aşamaz. |
| REQ-MSN-04 [P] | Mühimmat eklenip çıkarıldığında brüt ağırlık, toplam drag index ve tahmini yakıt akışı göstergeleri anında güncellenir. | Değerler REQ-CALC formülleriyle birebir aynıdır. |
| REQ-MSN-05 [P] | Planlamacı haritada rota noktaları (kalkış üssü, giriş noktası, hedef, dönüş üssü) işaretler veya koordinatı elle girer. | Rotada en az 1 HEDEF noktası bulunur; ilk ve son nokta bir üstür. Enlem −90..90, boylam −180..180. |
| REQ-MSN-06 [P] | Planlamacı haritada SAM tehdit konumu işaretler (tehdit tipi + koordinat). | Halka, tipin angajman yarıçapıyla çizilir. |
| REQ-MSN-07 [P] | Harita üzerinde son eklenen noktayı **Geri Al** ve tüm noktaları **Temizle** seçenekleri vardır. | — |

## 4. Hesaplama Motoru (CALC) — test oracle'ının kaynağı

Birimler: ağırlık ve yakıt **lb**, mesafe **NM**, hız **knot**, süre **saat**.

| ID | Gereksinim / formül |
|---|---|
| REQ-CALC-01 [P] | **Toplam drag index** = yüklenen mühimmatların drag index toplamı. |
| REQ-CALC-02 [P] | **Brüt ağırlık** = uçağın boş ağırlığı + mühimmat ağırlıkları toplamı + iç yakıt kapasitesi (tam yakıt varsayılır). |
| REQ-CALC-03 [P] | **Yakıt akışı** = taban yakıt akışı × (1 + toplam drag index × 0,005). |
| REQ-CALC-04 [P] | **Bacak mesafesi**: iki koordinat arası haversine formülüyle, dünya yarıçapı 3440,065 NM. |
| REQ-CALC-05 [S] | **Yer hızı** = seyir hızı − rüzgâr hızı (en kötü durum: tüm bacaklarda karşıdan rüzgâr). Yer hızı ≤ 0 ise hesap "UYGUN DEĞİL — rüzgâr limiti" döner. |
| REQ-CALC-06 [P] | **Sefer yakıtı** = Σ (bacak mesafesi ÷ yer hızı × yakıt akışı) + hedef üzerinde bekleme süresi (dakika ÷ 60) × yakıt akışı. |
| REQ-CALC-07 [P] | **Rezerv yakıt** = sefer yakıtının %10'u, ancak **en az 800 lb**. |
| REQ-CALC-08 [P] | **Gerekli yakıt** = sefer yakıtı + rezerv yakıt. |
| REQ-CALC-09 [P] | **Bingo yakıt** = son HEDEF noktasından dönüş üssüne kadarki bacakların yakıtı + rezerv yakıt. |
| REQ-CALC-10 [P] | **Joker yakıt** = bingo yakıt + 1000 lb. |
| REQ-CALC-11 [P] | **Uygunluk kararı**: aşağıdaki kontrollerin hepsi geçerse UYGUN, biri bile kalırsa UYGUN DEĞİL. Sonuç, kalan her kontrolün gerekçesini listeler. <br>• YAKIT: gerekli yakıt ≤ iç yakıt kapasitesi <br>• AĞIRLIK: brüt ağırlık ≤ MTOW <br>• İSTASYON: her istasyondaki yük ≤ azami yük ve uyumlu <br>• ROTA: tehditlerden kaçan rota bulunabildi (REQ-ROUTE) <br>• RÜZGÂR: yer hızı > 0 |
| REQ-CALC-12 [P] | Her hesap, girdileri ve sonuçlarıyla birlikte `FuelCalculation` olarak saklanır (geçmiş tutulur). |

## 5. Rota Optimizasyonu (ROUTE)

| ID | Gereksinim | Kabul kriteri |
|---|---|---|
| REQ-ROUTE-01 [S] | Sistem, ardışık rota noktaları arasında SAM halkalarından kaçan en kısa yolu **2D ızgara üzerinde A\*** ile bulur. | Hücre boyu 2 NM, 8 yönlü hareket. Halka yarıçapı + 2 NM güvenlik payı içindeki hücreler kapalıdır. |
| REQ-ROUTE-02 [P] | Başlangıç veya bitiş noktası bir tehdit halkasının içindeyse rota bulunamaz. | Sonuç: "UYGUN DEĞİL — rota noktası tehdit bölgesinde". Tehdit bölgesine **güvenlik payı dahildir** (yarıçap + 2 NM, bkz. REQ-ROUTE-01). |
| REQ-ROUTE-03 [P] | Tehdit yoksa rota, noktaları birleştiren düz çizgiye eşdeğer uzunluktadır. | Izgara kaynaklı sapma ≤ %5. |
| REQ-ROUTE-04 [P] | Bulunan rota haritada çizilir; hesaplamalar (REQ-CALC) bu rotanın uzunluğunu kullanır. | — |
| REQ-PERF-01 [P] | 10 tehdit ve 15 rota noktası içeren bir görevde rota + yakıt hesabı **≤ 5 saniye** sürer. | Performans testiyle doğrulanır. |

## 6. Hava Durumu (WX)

| ID | Gereksinim | Kabul kriteri |
|---|---|---|
| REQ-WX-01 [S] | Sistem rüzgâr hızı/yönü, sıcaklık ve basıncı bir hava durumu servisinden JSON olarak çeker. Prototipte bu servis **yerel olarak simüle edilir**. | Kullanıcı hava durumunu elle girmez. |
| REQ-WX-02 [P] | Hesap anındaki hava durumu `WeatherSnapshot` olarak saklanır. | — |
| REQ-WX-03 [P] | Servise ulaşılamazsa sistem çökmez: rüzgâr 0 kabul edilir, arayüzde "Hava durumu alınamadı, standart atmosfer kullanıldı" uyarısı gösterilir. | — |

## 7. Onay Akışı ve Bildirimler (FLOW, NOTIF)

Durumlar: **DRAFT → PENDING_REVIEW → APPROVED** veya **REVISION_REQUESTED → (düzenleme) → PENDING_REVIEW**

| ID | Gereksinim | Kabul kriteri |
|---|---|---|
| REQ-FLOW-01 [P] | Planlamacı görevi tek işlemle pilota gönderir. | Yalnızca son hesap UYGUN ise, hesaptan sonra görev değişmediyse ve pilot atanmışsa gönderilebilir. |
| REQ-FLOW-02 [P] | Pilot yalnızca kendisine atanmış görevleri görür. | Başka pilotun görevine erişim 403. |
| REQ-FLOW-03 [P] | Pilot görevi **ONAYLA** veya **REVİZYON TALEP ET** ile yanıtlar. | Revizyon gerekçe notu zorunlu, en az 10 karakter. Karar `MissionReview`'a yazılır. |
| REQ-FLOW-04 [P] | APPROVED görev değiştirilemez ve silinemez. | — |
| REQ-FLOW-05 [P] | Pilot görev ekranına giriş sonrası en fazla 3 tıklamayla ulaşır; rota, yakıt eşikleri ve tehditler tek ekranda görünür. | Selenium testiyle doğrulanır. |
| REQ-NOTIF-01 [P] | Görev pilota gönderildiğinde pilota, revizyon istendiğinde planlamacıya bildirim oluşur. | Okunmamış bildirim sayısı üst menüde görünür. |

## 8. Görsel Modüller (VIS)

| ID | Gereksinim | Kabul kriteri |
|---|---|---|
| REQ-VIS-01 [P] | **3D Hangar**: seçili uçak tipinin 3D modeli gösterilir; kullanıcı fareyle döndürür ve yakınlaştırır. | — |
| REQ-VIS-02 [P] | Yüklenen mühimmatlar 3D modelde ilgili istasyonun (x, y, z) konumunda görünür. | 3D sahnenin yanında test edilebilir bir yükleme listesi ve gösterge paneli bulunur. |
| REQ-VIS-03 [P] | Arayüz koyu temalıdır, kritik değerler yüksek kontrastlı (siyah üzerine yeşil) gösterilir; UYGUN DEĞİL durumu kırmızıdır. | — |

## 9. Kneeboard Çıktısı (KNEE)

| ID | Gereksinim | Kabul kriteri |
|---|---|---|
| REQ-KNEE-01 [S] | Pilot APPROVED görevi tek tuşla PDF (kneeboard) olarak indirir: rota noktaları, yükleme, yakıt değerleri (sefer, rezerv, bingo, joker), tehditler. | APPROVED olmayan görev için PDF üretilmez. PDF şifreleme kapsam dışı (ileri aşama). |

---

## 10. Kapsam Dışı [D]

- 3D/2D harita sunucusu, 1 m/piksel çözünürlük, 300 ms harita tepki süresi
- Çevrimdışı (offline-first) çalışma ve yerel önbellek
- Kapalı ağdan istihbarat veritabanı senkronizasyonu
- Gerçek hava durumu API'si (yerine simüle servis)
- Görev verilerinin AES-256 ile şifrelenmesi, PDF şifreleme
- Fiziksel sürükleme modeli (F = ½ρv²C_D·A) — yerine drag index modeli
- Tablet/dokunmatik özel arayüz (masaüstü öncelikli, duyarlı tasarım yeterli)
- Uçuş simülasyonu, aviyonik entegrasyon

## 11. Kaynak Belgelerdeki Çelişkiler ve Alınan Kararlar

| # | Çelişki | Karar |
|---|---|---|
| Ç-1 | Rota hesap süresi: KGB "min 5, max 7 sn"; Vizyon 2.4 ve 3.2.1 "max 5 sn"; Vizyon 5.1 "max 7 sn". "En az 5 sn" anlamsız. | **≤ 5 sn** (REQ-PERF-01). Alt sınır yok. |
| Ç-2 | Doğruluk: Vizyon 2.4 "%2 hata"; 1.2 ve 5.1 "%99 doğruluk". | Prototipte referans tablo yok; doğruluk, elle hesaplanmış beklenen değerlerle **±1 lb** tolerans içinde test edilir. |
| Ç-3 | "Parolalar AES-256 ile şifrelenmeli." Parolalar şifrelenmez, hash'lenir. | Parolalar **BCrypt** (REQ-AUTH-04). |
| Ç-4 | Hava durumu "dış kaynaktan JSON" alınmalı, ama "dışa bağımlı bulut servisi kullanılamaz" ve "internet kesikken tüm işlevler çalışmalı". | Yerel **simüle servis** + ulaşılamazsa standart atmosfer (REQ-WX-01, REQ-WX-03). |
| Ç-5 | Vizyon fiziksel sürükleme formülü veriyor; KGB ve SRS drag index toplamından söz ediyor. | **Drag index modeli** (REQ-CALC-01, REQ-CALC-03). |
