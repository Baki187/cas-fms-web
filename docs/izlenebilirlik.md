# Gereksinim İzlenebilirlik Matrisi

> Bu dosya üretilir, elle düzenlenmez: `node scripts/izlenebilirlik.mjs`
> Kaynak: `docs/gereksinimler.md` ve test kodundaki `@Tag("REQ-...")` etiketleri.

## Özet

| Ölçüt | Sayı |
|---|---|
| Toplam REQ (kapsam içi) | 62 |
| Testli REQ | 62 |
| Testsiz REQ | 0 |
| Unit test | 183 |
| Integration test | 108 |
| E2E test | 39 |
| REQ etiketi taşımayan test | 49 |

Sayılar **test metodu** sayısıdır. Parametreli bir test burada 1 sayılır; Maven çıktısında her parametre ayrı test
göründüğü için oradaki toplam daha yüksektir. Birden çok REQ doğrulayan test, her birinin satırında sayılır.

## Testi olmayan gereksinimler

Yok.

## Matris

| REQ | Açıklama | Test sayısı | Test sınıfları |
|---|---|---|---|
| REQ-AUTH-01 | Kullanıcı askeri sicil numarası ve parola ile giriş yapar. | 14 | AppUserDetailsServiceTest, AuthIT, LoginE2ETest, LoginRequestValidationTest |
| REQ-AUTH-02 | Askıya alınmış kullanıcı giriş yapamaz. | 6 | AdminUserIT, AppUserDetailsServiceTest, AuthIT, LoginE2ETest, SeedDataIT |
| REQ-AUTH-03 | Temel roller (dördüncü rol ve yetki sırası: REQ-AUTH-05): PLANNER (Görev Planlama Subayı), PILOT (Pilot/Silah Sistem… | 6 | AdminInventoryIT, AuthIT, CalculationApiIT, LoginE2ETest, MissionApiIT |
| REQ-AUTH-04 | Parolalar BCrypt ile hash'lenerek saklanır. | 2 | AuthIT, SeedDataIT |
| REQ-AUTH-05 | Dört rol vardır, yetki sırasına göre: SUPER_ADMIN (Süper Yönetici) > ADMIN (Yönetici) > PLANNER (Planlama Subayı),… | 9 | AuthIT, CalculationHistoryIT, KneeboardListIT, LoginE2ETest, NavigationE2ETest, SessionTerminationIT, UserPermissionPolicyTest |
| REQ-USER-01 | ADMIN yeni kullanıcı ekler. | 5 | AdminUserIT, SeedDataIT, UserAdminServiceTest, UserManagementE2ETest |
| REQ-USER-02 | ADMIN kullanıcının rolünü değiştirir. | 8 | AdminUpdateIT, AdminUserIT, SessionServiceTest, SessionTerminationIT, UserAdminServiceTest, UserManagementE2ETest |
| REQ-USER-03 | ADMIN kullanıcıyı askıya alır / yeniden etkinleştirir. | 7 | AdminUpdateIT, AdminUserIT, SessionServiceTest, SessionTerminationIT, SuperAdminIT, UserAdminServiceTest |
| REQ-USER-04 | ADMIN yalnızca PLANNER ve PILOT kullanıcılarını yönetebilir (ekleme, rol değiştirme, askıya alma). ADMIN veya… | 8 | SuperAdminIT, UserManagementE2ETest, UserPermissionPolicyTest |
| REQ-USER-05 | Sistemde her zaman en az bir aktif SUPER_ADMIN bulunur. Son aktif SUPER_ADMIN askıya alınamaz ve rolü düşürülemez. | 8 | SuperAdminIT, UserAdminServiceTest |
| REQ-USER-06 | Kullanıcı kendi parolasını değiştirir: mevcut parola doğru olmalı, yeni parola en az 8 karakter olmalı ve mevcut… | 10 | AccountE2ETest, PasswordChangeRequestValidationTest, ProfileIT, ProfileServiceTest |
| REQ-INV-01 | ADMIN mühimmat ekler/günceller/siler: ad, kategori (BOMB, POD, COUNTERMEASURE, OTHER), ağırlık (lbs), drag index, 3D… | 6 | AdminInventoryIT, InventoryE2ETest, MunitionRequestValidationTest, MunitionServiceTest |
| REQ-INV-02 | ADMIN mühimmatın hangi istasyonlara takılabileceğini (uyumluluk) tanımlar. | 2 | AdminInventoryIT, SeedDataIT |
| REQ-INV-03 | ADMIN uçak tipi performans verisini girer: boş ağırlık, azami kalkış ağırlığı (MTOW), iç yakıt kapasitesi, taban yakıt… | 3 | AdminInventoryIT, AdminUpdateIT, AircraftTypeRequestValidationTest |
| REQ-INV-04 | Her uçak tipinin istasyonları (hardpoint) vardır: istasyon no, azami yük (lbs), 3D konum (x, y, z). | 3 | AdminInventoryIT, AdminUpdateIT, InventoryE2ETest |
| REQ-INV-05 | ADMIN üs, filo ve uçak (kuyruk no) kayıtlarını yönetir. Uçak bir filoya, filo bir üsse bağlıdır. | 3 | AdminInventoryIT, AdminUpdateIT, InventoryE2ETest |
| REQ-INV-06 | ADMIN SAM tehdit tipi kütüphanesini yönetir: sistem adı, angajman yarıçapı (NM). | 3 | AdminInventoryIT, AdminUpdateIT, InventoryE2ETest |
| REQ-MSN-01 | Planlamacı görev oluşturur, listeler, günceller, siler (CRUD). | 10 | MissionApiIT, MissionFlowE2ETest, MissionListE2ETest, MissionServiceTest, MissionWorkspaceE2ETest |
| REQ-MSN-02 | Planlamacı göreve uçak (kuyruk no) ve pilot atar. | 6 | MissionApiIT, MissionFlowE2ETest, MissionServiceTest |
| REQ-MSN-03 | Planlamacı istasyonlara mühimmat yükler (loadout). | 12 | MissionApiIT, MissionFlowE2ETest, MissionLoadoutServiceTest, MissionServiceTest |
| REQ-MSN-04 | Mühimmat eklenip çıkarıldığında brüt ağırlık, toplam drag index ve tahmini yakıt akışı göstergeleri anında güncellenir. | 5 | LoadoutPreviewServiceTest, MissionApiIT, MissionFlowE2ETest |
| REQ-MSN-05 | Planlamacı haritada rota noktaları (kalkış üssü, giriş noktası, hedef, dönüş üssü) işaretler veya koordinatı elle girer. | 11 | MissionApiIT, MissionFlowE2ETest, MissionMapServiceTest, MissionPointValidationTest |
| REQ-MSN-06 | Planlamacı haritada SAM tehdit konumu işaretler (tehdit tipi + koordinat). | 4 | MissionApiIT, MissionMapServiceTest |
| REQ-MSN-07 | Harita üzerinde son eklenen noktayı Geri Al ve tüm noktaları Temizle seçenekleri vardır. | 1 | MissionWorkspaceE2ETest |
| REQ-CALC-01 | Toplam drag index = yüklenen mühimmatların drag index toplamı. | 2 | MissionApiIT, MissionCalculatorTest |
| REQ-CALC-02 | Brüt ağırlık = uçağın boş ağırlığı + mühimmat ağırlıkları toplamı + iç yakıt kapasitesi (tam yakıt varsayılır). | 2 | MissionApiIT, MissionCalculatorTest |
| REQ-CALC-03 | Yakıt akışı = taban yakıt akışı × (1 + toplam drag index × 0,005). | 3 | FuelFormulasTest, MissionApiIT, MissionCalculatorTest |
| REQ-CALC-04 | Bacak mesafesi: iki koordinat arası haversine formülüyle, dünya yarıçapı 3440,065 NM. | 6 | GeoUtilsTest, MissionCalculatorTest |
| REQ-CALC-05 | Yer hızı = seyir hızı − rüzgâr hızı (en kötü durum: tüm bacaklarda karşıdan rüzgâr). Yer hızı ≤ 0 ise hesap "UYGUN… | 5 | CalculationServiceTest, MissionCalculatorTest |
| REQ-CALC-06 | Sefer yakıtı = Σ (bacak mesafesi ÷ yer hızı × yakıt akışı) + hedef üzerinde bekleme süresi (dakika ÷ 60) × yakıt akışı. | 4 | MissionCalculatorTest |
| REQ-CALC-07 | Rezerv yakıt = sefer yakıtının %10'u, ancak en az 800 lb. | 2 | FuelFormulasTest, MissionCalculatorTest |
| REQ-CALC-08 | Gerekli yakıt = sefer yakıtı + rezerv yakıt. | 1 | MissionCalculatorTest |
| REQ-CALC-09 | Bingo yakıt = son HEDEF noktasından dönüş üssüne kadarki bacakların yakıtı + rezerv yakıt. | 4 | CalculationServiceTest, MissionCalculatorTest |
| REQ-CALC-10 | Joker yakıt = bingo yakıt + 1000 lb. | 1 | MissionCalculatorTest |
| REQ-CALC-11 | Uygunluk kararı: aşağıdaki kontrollerin hepsi geçerse UYGUN, biri bile kalırsa UYGUN DEĞİL. Sonuç, kalan her kontrolün… | 18 | CalculationApiIT, CalculationServiceTest, FeasibilityDecisionTableTest, MissionCalculatorTest, MissionFlowE2ETest |
| REQ-CALC-12 | Her hesap, girdileri ve sonuçlarıyla birlikte `FuelCalculation` olarak saklanır (geçmiş tutulur). | 4 | CalculationApiIT, CalculationServiceTest, MissionWorkspaceE2ETest |
| REQ-CALC-14 | Planlamacı, kendi görevlerine ait tüm hesapları tek listede görür; sonuca (UYGUN / UYGUN DEĞİL) ve tarih aralığına göre… | 7 | CalculationHistoryIT, MissionFlowE2ETest |
| REQ-ROUTE-01 | Sistem, ardışık rota noktaları arasında SAM halkalarından kaçan en kısa yolu 2D ızgara üzerinde A* ile bulur. | 7 | LocalProjectionTest, RoutePlannerTest |
| REQ-ROUTE-02 | Başlangıç veya bitiş noktası bir tehdit halkasının içindeyse rota bulunamaz. | 5 | CalculationApiIT, CalculationServiceTest, MissionWorkspaceE2ETest, RoutePlannerTest |
| REQ-ROUTE-03 | Tehdit yoksa rota, noktaları birleştiren düz çizgiye eşdeğer uzunluktadır. | 2 | RoutePlannerTest |
| REQ-ROUTE-04 | Bulunan rota haritada çizilir; hesaplamalar (REQ-CALC) bu rotanın uzunluğunu kullanır. | 3 | CalculationApiIT, MissionWorkspaceE2ETest, RoutePlannerTest |
| REQ-PERF-01 | 10 tehdit ve 15 rota noktası içeren bir görevde rota + yakıt hesabı ≤ 5 saniye sürer. | 1 | RoutePerformanceTest |
| REQ-WX-01 | Sistem rüzgâr hızı/yönü, sıcaklık ve basıncı bir hava durumu servisinden JSON olarak çeker. Prototipte bu servis yerel… | 5 | CalculationServiceTest, MockWeatherHttpIT, WeatherSimulatorTest |
| REQ-WX-02 | Hesap anındaki hava durumu `WeatherSnapshot` olarak saklanır. | 1 | CalculationApiIT |
| REQ-WX-03 | Servise ulaşılamazsa sistem çökmez: rüzgâr 0 kabul edilir, arayüzde "Hava durumu alınamadı, standart atmosfer… | 10 | CalculationApiIT, CalculationServiceTest, HttpWeatherClientTest, SystemStatusIT |
| REQ-FLOW-01 | Planlamacı görevi tek işlemle pilota gönderir. | 19 | MissionFlowApiIT, MissionFlowE2ETest, MissionFlowServiceTest, MissionTest, MissionWorkspaceE2ETest |
| REQ-FLOW-02 | Pilot yalnızca kendisine atanmış görevleri görür. | 6 | MissionFlowApiIT, MissionFlowServiceTest, MissionListE2ETest |
| REQ-FLOW-03 | Pilot görevi ONAYLA veya REVİZYON TALEP ET ile yanıtlar. | 9 | MissionFlowApiIT, MissionFlowE2ETest, MissionFlowServiceTest, ReviewRequestValidationTest |
| REQ-FLOW-04 | APPROVED görev değiştirilemez ve silinemez. | 5 | MissionApiIT, MissionFlowApiIT, MissionServiceTest, MissionWorkspaceE2ETest |
| REQ-FLOW-05 | Pilot görev ekranına giriş sonrası en fazla 3 tıklamayla ulaşır; rota, yakıt eşikleri ve tehditler tek ekranda görünür. | 1 | MissionFlowE2ETest |
| REQ-NOTIF-01 | Görev pilota gönderildiğinde pilota, revizyon istendiğinde planlamacıya bildirim oluşur. | 10 | MissionFlowApiIT, MissionFlowE2ETest, MissionFlowServiceTest, NotificationServiceTest |
| REQ-NOTIF-02 | Kullanıcı tüm bildirimlerini sayfalı olarak görür, okunmuş/okunmamış diye filtreler. | 6 | AccountE2ETest, MissionFlowE2ETest, NotificationPageIT |
| REQ-VIS-01 | 3D Hangar: seçili uçak tipinin 3D modeli gösterilir; kullanıcı fareyle döndürür ve yakınlaştırır. | 1 | MissionWorkspaceE2ETest |
| REQ-VIS-02 | Yüklenen mühimmatlar 3D modelde ilgili istasyonun (x, y, z) konumunda görünür. | 1 | MissionWorkspaceE2ETest |
| REQ-VIS-03 | Arayüz koyu temalıdır, kritik değerler yüksek kontrastlı (siyah üzerine yeşil) gösterilir; UYGUN DEĞİL durumu… | 1 | MissionWorkspaceE2ETest |
| REQ-KNEE-01 | Pilot APPROVED görevi tek tuşla PDF (kneeboard) olarak indirir: rota noktaları, yükleme, yakıt değerleri (sefer,… | 7 | KneeboardPdfGeneratorTest, MissionFlowApiIT |
| REQ-KNEE-02 | Pilot, onayladığı tüm görevlerin uçuş kartlarını tek listede görür ve indirir. | 2 | KneeboardListIT, MissionFlowE2ETest |
| REQ-SYS-01 | SUPER_ADMIN sistem duyurusu yayınlar; duyuru aktifken giriş yapmış tüm kullanıcıların ekranının üstünde görünür. | 5 | SeedDataIT, SuperAdminIT, SystemSettingServiceTest, SystemSettingsE2ETest |
| REQ-SYS-02 | SUPER_ADMIN bakım modunu açıp kapatır. Bakım modu açıkken SUPER_ADMIN dışındaki kullanıcılar giriş yapamaz ve API… | 12 | SeedDataIT, SessionTerminationIT, SuperAdminIT, SystemSettingCacheTest, SystemSettingServiceTest, SystemSettingsE2ETest |
| REQ-SYS-03 | Her ayar değişikliği `AuditLog`'a yazılır. | 3 | SuperAdminIT, SystemSettingServiceTest |
| REQ-DASH-01 | Her rolün bir özet panosu vardır; giriş sonrası kullanıcı kendi panosuna yönlendirilir. | 3 | DashboardE2ETest, LoginE2ETest |
| REQ-DASH-02 | Pano verileri veritabanından anlık hesaplanır; kullanıcı yalnızca kendi rolünün panosuna erişir. | 13 | DashboardE2ETest, DashboardIT, MissionDashboardServiceTest, MissionFlowApiIT |
