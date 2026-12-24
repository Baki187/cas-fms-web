# CAS-FMS Web Prototipi — Yol Haritası

> Amaç: Yazılım Doğrulama ve Geçerleme dersi için unit, integration, Mockito, Selenium ve AI Agent testlerinin yazılacağı, CI/CD pipeline'ında koşan bir web uygulaması. İkincil amaç: CAS-FMS'in gösterilebilir prototipi.
> Gereksinimler: `docs/gereksinimler.md`
> İlke: **Basit tut.** Derste işlenmeyen bir teknolojiyi yalnızca vazgeçilmezse ekle.

---

## 1. Teknoloji Stack'i

### Backend — `backend/`
- Java 21, Spring Boot 3, Maven
- Spring Web, Spring Data JPA, Bean Validation
- Spring Security: **oturum (session) tabanlı giriş**, 4 rol, BCrypt. JWT yok.
- PostgreSQL + Flyway (şema sürümleme + kurgusal başlangıç verisi)
- springdoc-openapi (Swagger UI — AI Agent API'yi buradan okur)
- OpenPDF (kneeboard)
- Lombok

### Frontend — `frontend/`
- React + TypeScript + Vite
- React Three Fiber + drei (`OrbitControls`, `useGLTF`) — 3D hangar
- react-leaflet + OpenStreetMap — harita
- Tailwind CSS — koyu tema, yeşil vurgu
- Derlenen çıktı Spring Boot'un `static/` klasörüne kopyalanır → **tek uygulama, tek adres** (`http://localhost:8080`)

### Veritabanı
- Yerelde: `docker-compose.yml` ile PostgreSQL 16
- CI'da: GitHub Actions `services: postgres` (Testcontainers gerekmez)

### AI Agent — `agent/`
- Düz Java modülü; LLM'e `java.net.http.HttpClient` ile REST çağrısı (ek kütüphane yok)
- Sağlayıcı: Groq veya Gemini ücretsiz katman (anahtar GitHub Secret'ta). Yerelde alternatif: Ollama.

### CI/CD
- GitHub Actions
- Deploy: Docker imajı → Render ücretsiz katman (veritabanı: Neon ücretsiz katman)

---

## 2. Mimari Kurallar

1. Katmanlar: `controller → service → repository`. Controller'da iş mantığı yok.
2. **Hesaplama motoru saf Java'dır** (`calc` paketi): Spring, JPA, veritabanı bağımlılığı yok. Girdi: basit kayıt (record) nesneleri, çıktı: sonuç nesnesi. → Unit testlerin ana hedefi.
3. A\* rota algoritması da saf Java'dır (`route` paketi).
4. Hava durumu `WeatherClient` arayüzü arkasındadır → testte Mockito ile taklit edilir.
5. Entity'ler controller'dan dışarı verilmez; DTO kullanılır.
6. Kod isimleri İngilizce, arayüz metinleri Türkçe.
7. Arayüzdeki her test edilecek öğede `data-testid` bulunur (Selenium için).
8. 3D sahne yalnızca görseldir; aynı bilgi her zaman yanındaki panelde metin olarak da bulunur.
9. Testler gereksinim numarasını taşır: `@Tag("REQ-CALC-07")` ve `@DisplayName("REQ-CALC-07: Rezerv yakıt en az 800 lb")`.
10. Kritik hesaplama testlerinin **beklenen değerlerini Baki belirler** (test oracle). Bu değerler kodu yazan tarafından uydurulmaz.

---

## 3. Veri Modeli — 19 Entity

| # | Entity | Türkçe | Temel alanlar |
|---|---|---|---|
| 1 | `User` | Kullanıcı | serviceNumber (sicil no), passwordHash, fullName, rank, role, active |
| 2 | `AuditLog` | Denetim kaydı | actor, action, targetUser, settingKey, oldValue, newValue, createdAt |
| 3 | `Notification` | Bildirim | recipient, mission, message, read, createdAt |
| 4 | `AirBase` | Üs | name, icaoCode, latitude, longitude |
| 5 | `Squadron` | Filo | name, airBase |
| 6 | `AircraftType` | Uçak tipi | name, category, emptyWeightLb, mtowLb, internalFuelLb, baseFuelFlowLbPerHr, cruiseSpeedKt, modelFile |
| 7 | `Aircraft` | Uçak | tailNumber, aircraftType, squadron |
| 8 | `Hardpoint` | İstasyon | aircraftType, stationNo, maxLoadLb, posX, posY, posZ |
| 9 | `Munition` | Mühimmat | name, category, weightLb, dragIndex, modelFile |
| 10 | `HardpointCompatibility` | İstasyon uyumluluğu | hardpoint, munition |
| 11 | `Mission` | Görev | name, status, planner, pilot, aircraft, loiterMinutes, createdAt, updatedAt |
| 12 | `MissionLoadout` | Görev yüklemesi | mission, hardpoint, munition |
| 13 | `Waypoint` | Rota noktası | mission, sequenceNo, type (BASE / IP / TARGET), latitude, longitude |
| 14 | `ThreatType` | Tehdit tipi | name, engagementRadiusNm |
| 15 | `ThreatSite` | Tehdit konumu | mission, threatType, latitude, longitude |
| 16 | `WeatherSnapshot` | Hava durumu kaydı | windSpeedKt, windDirectionDeg, temperatureC, pressureHpa, fetchedAt, fallbackUsed |
| 17 | `FuelCalculation` | Yakıt hesabı | mission, weatherSnapshot, totalDragIndex, grossWeightLb, fuelFlow, tripFuelLb, reserveFuelLb, requiredFuelLb, bingoFuelLb, jokerFuelLb, routeLengthNm, feasible, reasons, calculatedAt |
| 18 | `MissionReview` | Görev incelemesi | mission, pilot, decision (APPROVE / REVISION), note, createdAt |
| 19 | `SystemSetting` | Sistem ayarı | key, value, updatedBy, updatedAt |

Başlangıç verisi (Flyway): 2 üs, 3 filo, 3 uçak tipi (F-16C Blok 50, F-16D Blok 40, F-4E 2020), 6 uçak, tiplere göre istasyonlar, ~8 mühimmat (Mk-82, Mk-84, GBU-12, hedefleme podu, EW podu, karşı tedbir vb.), 4 SAM tipi, her rolden demo kullanıcılar. **Tüm sayısal değerler kurgusaldır.**

---

## 4. Repo Yapısı

```
cas-fms-web/
├── backend/             Spring Boot (Maven)
├── frontend/            React + Vite
├── agent/               AI Agent (Java)
├── docs/
│   ├── kaynak/          Vizyon-Kapsam, Kullanıcı Gereksinim, SRS 3. Kısım (orijinal)
│   ├── gereksinimler.md
│   └── ROADMAP.md
├── docker-compose.yml
└── .github/workflows/pipeline.yml
```

---

## 5. Test Stratejisi (derste işlenenlerle sınırlı)

| Seviye | Araç | Hedef | Örnek |
|---|---|---|---|
| Unit | JUnit 5 | `calc` ve `route` paketleri, validasyon kuralları | Rezerv yakıt 799 / 800 / 801 lb sınırları; A\* tehdit içinden geçmez |
| Unit + Mockito | JUnit 5 + Mockito | Servis katmanı (repository ve `WeatherClient` taklit edilir) | Hava servisi hata verince standart atmosfere düşülüyor mu? Uyumsuz mühimmat reddediliyor mu? |
| Integration | `@SpringBootTest` + gerçek Postgres | Controller → service → DB akışı, güvenlik | Görev oluştur → hesapla → gönder; PILOT başka pilotun görevine 403 alır |
| E2E | Selenium (headless Chrome) | Kullanıcı senaryoları | Planlamacı görev hazırlar → pilot onaylar → PDF iner |
| AI Agent | LLM + REST çağrıları | Gereksinim analizi, eksik test tespiti, keşif testi | Çelişki raporu; testi olmayan REQ listesi; agent'ın ürettiği senaryoları API'de koşturup rapor |
| Performans | JUnit `assertTimeout` | REQ-PERF-01 | 10 tehdit + 15 nokta ≤ 5 sn |

Maven ayrımı: unit testler `*Test.java` (Surefire), integration testler `*IT.java` (Failsafe), Selenium testleri `*E2ETest.java` ayrı profilde.

---

## 6. CI/CD Pipeline

```
push → build → unit (+Mockito) → integration → E2E (Selenium) → AI Agent → deploy
```

- Her aşama bir öncekine bağlı (`needs:`); biri kırmızıysa sonrakiler koşmaz.
- Test raporları her aşamada artifact olarak yüklenir.
- AI Agent raporu `agent-report.md` olarak artifact'e eklenir; kritik bulguda pipeline durur.

---

## 7. Takvim (16 Aralık – 3 Ocak)

Finaller 4 Ocak'ta başlıyor ve paralelde başka projeler var. Takvim sıkı; gecikme olursa **Bölüm 8**'deki sırayla kesilir.

| Tarih | Faz | Çıktı |
|---|---|---|
| 16–17 Ara | **0. Temel** | Repo iskeleti, docker-compose, Flyway, sadece build yapan CI |
| 17–19 Ara | **1. Domain** | 18 entity, başlangıç verisi, giriş + 3 rol, admin CRUD API'leri |
| 20–21 Ara | **2. Hesaplama + Rota** | `calc` + `route` paketleri, hava durumu simülasyonu, **bunların unit testleri** (beklenen değerler Baki'den) |
| 22–23 Ara | **3. Frontend temel** | Giriş, admin panelleri, görev listesi/formu, pilot ekranı |
| 24–27 Ara | **4. Görsel şov** | 3D hangar (yükleme + göstergeler), harita (rota, SAM, A\* çizimi). **26 Ara'da 3D bitmediyse basitleştir.** |
| 28 Ara | **5. Akış** | Onay/revizyon, bildirimler, kneeboard PDF |
| 29–31 Ara | **6. Testler** | Mockito, integration, Selenium testleri; pipeline'a bağlama |
| 1–2 Oca | **7. AI Agent** | Gereksinim analizi + eksik test tespiti + senaryo koşturma + rapor |
| 3 Oca | **8. Deploy** | Docker imajı, Render, canlı link, README |

## 8. Gecikme Olursa Kesme Sırası

Önce kesilen en üstte. **Testler, CI/CD ve AI Agent asla kesilmez** — ders bunlardan notlanır.

1. Kneeboard PDF
2. Bildirimler (entity kalır, arayüz gösterimi kalkar)
3. Canlı deploy (yerine pipeline'da Docker imajı üretimi "deploy" sayılır)
4. Harita etkileşimi (koordinatlar formdan girilir, harita sadece gösterir)
5. 3D hangarda mühimmat yerleşimi (yalnızca döndürülebilir uçak modeli kalır)
