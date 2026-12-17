# CAS-FMS — Taktik Görev Planlama ve Muharebe Yarıçapı Hesaplama Sistemi

[![CAS-FMS Pipeline](https://github.com/Baki187/cas-fms-web/actions/workflows/pipeline.yml/badge.svg)](https://github.com/Baki187/cas-fms-web/actions/workflows/pipeline.yml)

CAS-FMS, bir görev için uçak yüklemesini, rotayı ve tehditleri alıp yakıt ihtiyacını (sefer, rezerv, bingo, joker) ve görevin uygunluğunu hesaplayan bir web prototipidir. SAM tehditlerinden kaçan rota A\* algoritmasıyla bulunur; planlamacı görevi hazırlar, pilot onaylar.

Proje, **Yazılım Doğrulama ve Geçerleme** dersi için geliştirilmektedir. Asıl amaç unit, Mockito, integration, Selenium ve AI Agent testlerinin CI/CD pipeline'ında koştuğu bir yapı kurmaktır. Tüm uçak, mühimmat ve tehdit verileri **kurgusaldır**.

## Teknoloji Stack'i

| Katman | Teknolojiler |
|---|---|
| Backend | Java 21, Spring Boot 3, Spring Web / Data JPA / Validation / Security, Flyway, springdoc-openapi, Lombok |
| Frontend | React, TypeScript, Vite, Tailwind CSS, React Router |
| Veritabanı | PostgreSQL 16 (yerelde Docker) |
| Test | JUnit 5, Mockito, Spring Boot Test, Selenium |
| CI/CD | GitHub Actions |

## Gereksinimler

- Java 21 (JDK)
- Node.js 20 veya üzeri
- Docker Desktop

## Yerelde Çalıştırma (Windows)

```powershell
# 1. Veritabanı (PostgreSQL, host portu 5433)
docker compose up -d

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

## IntelliJ IDEA ile Çalıştırma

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

PostgreSQL container'ı `restart: unless-stopped` ile tanımlıdır: bir kez `docker compose up -d` çalıştırıldıktan sonra Docker Desktop her açıldığında kendiliğinden başlar.

## Geliştirme Modu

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
.\mvnw.cmd verify   # unit + integration testler (*IT.java) — önce docker compose up -d
```

## Dokümanlar

- [Yol Haritası](docs/ROADMAP.md)
- [Gereksinim Listesi](docs/gereksinimler.md)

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
