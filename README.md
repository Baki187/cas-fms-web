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

<!-- 3D modeller ve diğer üçüncü taraf varlıklar eklendikçe doldurulacak. -->
