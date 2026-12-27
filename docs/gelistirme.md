# Geliştirme rehberi

Uygulamayı yalnızca çalıştırmak için bu sayfa gerekmez: [README, Hızlı başlangıç](../README.md#hızlı-başlangıç).

## Kurulum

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

`docs/gereksinimler.md` ile testlerdeki `@Tag("REQ-...")` etiketlerini eşleştirip [docs/izlenebilirlik.md](izlenebilirlik.md) dosyasını yeniden yazar. Test veya gereksinim eklendiğinde tekrar çalıştırılır.
