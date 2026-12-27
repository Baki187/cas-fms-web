# CAS-FMS — Taktik Görev Planlama ve Muharebe Yarıçapı Hesaplama Sistemi

[![CAS-FMS Pipeline](https://github.com/Baki187/cas-fms-web/actions/workflows/pipeline.yml/badge.svg?branch=main)](https://github.com/Baki187/cas-fms-web/actions/workflows/pipeline.yml)

## Hızlı başlangıç

Gereken tek şey: **[Docker Desktop](https://www.docker.com/products/docker-desktop/)** (açık ve çalışır durumda). Proje klasöründe:

```powershell
docker compose up --build
```

İlk çalıştırma birkaç dakika sürebilir (bağımlılıklar indirilir). Ardından: **http://localhost:8080**

Demo kullanıcılar (hepsinin parolası `Test1234!`):

| Sicil no | Rol | Parola |
|---|---|---|
| 900001 | Süper Yönetici (SUPER_ADMIN) | `Test1234!` |
| 100001 | Yönetici (ADMIN) | `Test1234!` |
| 200001, 200002 | Planlama Subayı (PLANNER) | `Test1234!` |
| 300001, 300002 | Pilot (PILOT) | `Test1234!` |
| 300003 | Pilot, hesabı askıda (giriş reddedilir) | `Test1234!` |

Durdurmak için `Ctrl+C`, ardından `docker compose down` (veriler korunur). 8080 ve 5433 portları boş olmalıdır.

### Hazır imajla (derlemeden)

Docker imajı GitHub Container Registry'den de çekilebilir. İmaj her başarılı `main` push'unda pipeline tarafından yayınlanır:

```powershell
docker pull ghcr.io/baki187/cas-fms-web:latest
docker tag ghcr.io/baki187/cas-fms-web:latest cas-fms   # docker-compose.yml'in kullandığı ad
docker compose up --no-build                            # uygulama + PostgreSQL
```

Belirli bir sürüm için `latest` yerine commit SHA'sı yazılır.

**CI/CD:** GitHub Actions kullanılır: derleme → unit → integration ve kalite kapısı → E2E (Selenium) → AI Agent (kapsanmamış koda test yazar, insan incelemesi için PR açar) → Docker imajı. Bir aşama kalırsa sonrakiler koşmaz. Çalışmalar deponun [**Actions** sekmesinde](https://github.com/Baki187/cas-fms-web/actions) görülür; ayrıntı: [docs/pipeline.md](docs/pipeline.md).

## Proje hakkında

CAS-FMS, bir görev için uçak yüklemesini, rotayı ve tehditleri alıp yakıt ihtiyacını (sefer, rezerv, bingo, joker) ve görevin uygunluğunu hesaplayan bir web prototipidir. SAM tehditlerinden kaçan rota A\* algoritmasıyla bulunur; planlamacı görevi hazırlar, pilot onaylar.

Proje, **Yazılım Doğrulama ve Geçerleme** dersi için geliştirilmektedir. Asıl amaç unit, Mockito, integration, Selenium ve AI Agent testlerinin CI/CD pipeline'ında koştuğu bir yapı kurmaktır. Tüm uçak, mühimmat ve tehdit verileri **kurgusaldır**.

## Teknoloji Stack'i

| Katman | Teknolojiler |
|---|---|
| Backend | Java 21, Spring Boot 3, Spring Web / Data JPA / Validation / Security, Flyway, springdoc-openapi, Lombok |
| Frontend | React, TypeScript, Vite, Tailwind CSS, React Router |
| Veritabanı | PostgreSQL 16 (yerelde Docker) |
| Test | JUnit 5, Mockito, Spring Boot Test, JaCoCo, Selenium |
| AI Agent | Java 21, Gemini API |
| CI/CD | GitHub Actions |

## Geliştirici Kurulumu

Gerekenler:

- Java 21 (JDK)
- Node.js 20 veya üzeri
- Docker Desktop

### Yerelde Çalıştırma (Windows)

```powershell
# 1. Yalnızca veritabanı (PostgreSQL, host portu 5433)
docker compose up -d db

# 2. Frontend derleme (çıktı backend/src/main/resources/static içine gider)
cd frontend
npm install
npm run build

# 3. Backend
cd ..\backend
.\mvnw.cmd spring-boot:run
```

| Adres | Açıklama |
|---|---|
| http://localhost:8080 | Uygulama |
| http://localhost:8080/swagger-ui/index.html | Swagger UI (API dokümantasyonu) |
| http://localhost:8080/api/health | Sağlık kontrolü |

`docker compose up -d` (servis adı olmadan) uygulamanın container'ını da başlatır ve 8080 portunu tutar; geliştirirken `db` ile çalıştırın. Uygulama container'ı açık kaldıysa: `docker compose stop app`.

**Veritabanları:** Container ilk kez kurulduğunda iki veritabanı oluşur: `casfms` (uygulama) ve `casfms_test` (integration testleri). Oluşturan betik (`docker/initdb/`) yalnızca boş bir volume'da çalışır. Volume'u bu betikten önce kurulmuşsa iki yoldan biri bir kez uygulanır:

```powershell
# a) Sıfırdan kurulum: casfms içindeki TÜM VERİ SİLİNİR
docker compose down -v --remove-orphans
docker compose up -d db

# b) Veriyi koruyarak yalnızca test veritabanını ekleme
docker compose down --remove-orphans
docker compose up -d db
docker exec casfms-postgres createdb -U casfms casfms_test
```

### IntelliJ IDEA ile Çalıştırma

Hazır çalıştırma yapılandırmaları `.run/` klasöründedir; IntelliJ projeyi açınca sağ üstteki Run menüsünde görünür. Backend yapılandırmaları JDK olarak IntelliJ'de **"21"** adıyla kayıtlı SDK'yı kullanır.

| Yapılandırma | Ne yapar |
|---|---|
| **CAS-FMS - Backend + Frontend** | İkisini birlikte başlatır (geliştirme için önerilen) |
| Backend - Spring Boot | `mvn spring-boot:run` → http://localhost:8080 |
| Frontend - Dev sunucusu | `npm run dev` → http://localhost:5173 |
| Frontend - npm install | Bağımlılıkları kurar (ilk seferde) |
| Frontend - Build | `npm run build` → çıktı Spring Boot `static/` klasörüne |
| Backend - Unit testler | `mvn test` |
| Backend - Tüm testler (verify) | `mvn verify` (unit + integration, PostgreSQL gerekir) |
| Backend - E2E testler (Selenium) | `mvn -Pe2e verify` (önce E2E ortamı başlatılır) |

PostgreSQL container'ı `restart: unless-stopped` ile tanımlıdır: bir kez `docker compose up -d db` çalıştırıldıktan sonra Docker Desktop her açıldığında kendiliğinden başlar.

### Geliştirme Modu

Backend çalışırken (`.\mvnw.cmd spring-boot:run`), ayrı bir terminalde:

```powershell
cd frontend
npm run dev
```

http://localhost:5173 adresi açılır; kod değişiklikleri anında yansır. `/api` istekleri Vite proxy'si ile 8080'e gider.

## Testleri Çalıştırma

```powershell
cd backend
.\mvnw.cmd test     # yalnızca unit testler (*Test.java) — veritabanı gerekmez
.\mvnw.cmd verify   # unit + integration testler (*IT.java) + kapsam kapısı — önce docker compose up -d db
```

Integration testleri `test` profiliyle ayrı `casfms_test` veritabanında çalışır. Bu veritabanı her çalıştırmanın başında silinip yeniden kurulur; `casfms` içindeki veriler etkilenmez. Başka bir adres için `TEST_DB_URL` ortam değişkeni kullanılır (veritabanı adı `_test` ile bitmelidir).

### E2E testleri (Selenium)

Testler ayrı bir ortamda koşar: uygulama **8081**, PostgreSQL **5434**, kendi volume'u. Geliştirme ortamına (8080, 5433, `casfms` veritabanı) dokunmaz. Google Chrome kurulu olmalıdır; sürücüyü Selenium Manager kendisi indirir (ilk çalıştırmada internet gerekir).

```powershell
# 1. Ortamı başlat (repo kökünde; --wait uygulama hazır olana kadar bekler)
docker compose -p casfms-e2e -f docker-compose.yml -f docker-compose.e2e.yml up -d --build --wait

# 2. Yalnızca E2E testlerini (*E2ETest.java) çalıştır
cd backend
.\mvnw.cmd -Pe2e verify

# 3. Ortamı kapat (repo kökünde; E2E verisini de siler)
cd ..
docker compose -p casfms-e2e -f docker-compose.yml -f docker-compose.e2e.yml down -v
```

| Ortam değişkeni | Varsayılan | Anlamı |
|---|---|---|
| `E2E_BASE_URL` | `http://localhost:8081` | Test edilen adres |
| `E2E_HEADLESS` | `true` | `false` ise tarayıcı penceresi görünür |

Tarayıcıyı izleyerek tek bir test sınıfı çalıştırma:

```powershell
$env:E2E_HEADLESS = "false"
.\mvnw.cmd -Pe2e verify "-Dit.test=LoginE2ETest"
Remove-Item Env:E2E_HEADLESS
```

Başarısız testin o anki ekran görüntüsü `backend/target/e2e-screenshots/` altına test adıyla kaydedilir. Normal `mvnw.cmd verify` E2E testlerini çalıştırmaz.

### Test kapsamı (JaCoCo)

`mvnw.cmd verify`, unit ve integration testlerinin birleşik kapsam raporunu üretir: `backend/target/site/jacoco-merged/index.html` (XML: aynı klasörde `jacoco.xml`). Birleşik satır kapsamı **%92**'nin, `calc` veya `route` paketinde satır kapsamı **%95**'in ya da dal kapsamı **%90**'ın altına düşerse `verify` başarısız olur. DTO'lar, `config` paketi, `CasFmsApplication` ve exception sınıfları ölçüme girmez.

### Gereksinim izlenebilirlik matrisi

```powershell
node scripts/izlenebilirlik.mjs   # repo kökünde; yalnızca Node gerekir, npm install gerekmez
```

`docs/gereksinimler.md` ile testlerdeki `@Tag("REQ-...")` etiketlerini eşleştirip [docs/izlenebilirlik.md](docs/izlenebilirlik.md) dosyasını yeniden yazar. Test veya gereksinim eklendiğinde tekrar çalıştırılır.

## Dokümanlar

- [Yol Haritası](docs/ROADMAP.md)
- [Gereksinim Listesi](docs/gereksinimler.md)
- [İzlenebilirlik Matrisi](docs/izlenebilirlik.md)
- [CI/CD Pipeline](docs/pipeline.md)
- [AI Agent](docs/ai-agent.md)

## Lisanslar ve Atıflar

### 3D uçak modelleri

| Dosya | Model | Yazar | Lisans |
|---|---|---|---|
| `frontend/public/models/f16.glb` | [F-16 Fighting Falcon - Fighter Jet - Free](https://sketchfab.com/3d-models/f-16-fighting-falcon-fighter-jet-free-f0b00989e5634764848ef2c235c64db5) | [bohmerang](https://sketchfab.com/bohmerang) | [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/) |
| `frontend/public/models/f4e.glb` | [McDonnell Douglas F-4 Phantom II](https://sketchfab.com/3d-models/mcdonnell-douglas-f-4-phantom-ii-1ea38a66a59048529d27b24a570c5e07) | [andertan](https://sketchfab.com/andertan) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |

Modellerde yapılan değişiklikler: **renk ve çıkartmalar değiştirilmiştir**; ölçek ve konum normalize edilmiş, dosyalar sıkıştırılmıştır. F-16'da kapalı iniş takımı kopyası çıkarılmıştır. F-4'te harici yükler ve yük rafları çıkarılmış, özgün dokuların hiçbiri dağıtılmamış, iniş takımı uygulama kodunda eklenmiştir.

**Değiştirilmiş F-16 modeli de CC BY-NC-SA 4.0 altındadır** (ticari kullanım yapılamaz, aynı lisansla paylaşılır).

### Diğer varlıklar

| Dosya | Kaynak | Lisans |
|---|---|---|
| `frontend/public/hdri/small_hangar_01_1k.hdr` | [Poly Haven — Small Hangar 01](https://polyhaven.com/a/small_hangar_01) | CC0 |
| `frontend/public/decals/roundel.svg` | [Wikimedia Commons — Roundel of Turkey.svg](https://commons.wikimedia.org/wiki/File:Roundel_of_Turkey.svg), AtilimGunesBaydin | Kamu malı (public domain) |
| `frontend/public/decals/flag-tr.svg` | Bu proje için resmi oranlara göre çizildi | — |

### Harita

Altlık karoları © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright) (ODbL); atıf haritanın sağ altında gösterilir. Harita kütüphanesi: [Leaflet](https://leafletjs.com/) (BSD-2-Clause) ve react-leaflet. Karolar `tile.openstreetmap.org` adresinden alınır ([kullanım politikası](https://operations.osmfoundation.org/policies/tiles/)); harita için internet gerekir.

### Harici yükler

Harici yüklerin 3D şekilleri gerçek ürün modelleri değildir; uygulama kodunda üretilen genel geometrilerdir.
