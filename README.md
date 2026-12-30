# CAS-FMS — Taktik Görev Planlama ve Muharebe Yarıçapı Hesaplama Sistemi

[![CAS-FMS Pipeline](https://github.com/Baki187/cas-fms-web/actions/workflows/pipeline.yml/badge.svg?branch=main)](https://github.com/Baki187/cas-fms-web/actions/workflows/pipeline.yml)

## Proje nedir

CAS-FMS, bir görev için uçak yüklemesini, rotayı ve tehditleri alıp yakıt ihtiyacını (sefer, rezerv, bingo, joker) ve görevin uygunluğunu hesaplayan bir web prototipidir. SAM tehditlerinden kaçan rota A\* algoritmasıyla bulunur; planlamacı görevi hazırlar, pilot onaylar. Proje **Yazılım Doğrulama ve Geçerleme** dersi için geliştirilmiştir: asıl amaç unit, Mockito, integration, Selenium ve AI Agent testlerini bir CI/CD pipeline'ında koşturmaktır. Uçak, mühimmat ve tehdit adları gerçek sistemlerden alınmıştır; ağırlık, sürükleme indeksi, yakıt ve tehdit menzili gibi **sayısal değerler temsilîdir**, gerçek sistem verileri kullanılmamıştır.

**Teknolojiler:** Java 21, Spring Boot 3, PostgreSQL 16 · React, TypeScript, Vite · JUnit 5, Mockito, JaCoCo, Selenium · Docker, GitHub Actions · Gemini API (AI Agent)

## Hızlı başlangıç

Gereken tek şey: **[Docker Desktop](https://www.docker.com/products/docker-desktop/)** (açık ve çalışır durumda). Proje klasöründe:

```powershell
docker compose up --build
```

İlk çalıştırma birkaç dakika sürebilir (bağımlılıklar indirilir). Ardından: **http://localhost:8080**

Demo kullanıcılar (hepsinin parolası `Test1234!`):

| Sicil no | Rol | Ne yapar |
|---|---|---|
| 200001, 200002 | Planlama Subayı (PLANNER) | Görev hazırlar, hesaplar, onaya gönderir |
| 300001, 300002 | Pilot (PILOT) | Kendine atanan görevi inceler, onaylar veya revizyon ister |
| 100001 | Yönetici (ADMIN) | Envanter ve kullanıcı yönetimi |
| 900001 | Süper Yönetici (SUPER_ADMIN) | Sistem ayarları, duyuru, bakım modu |
| 300003 | Pilot, hesabı askıda | Giriş reddedilir (bilerek) |

Durdurmak için `Ctrl+C`, ardından `docker compose down` (veriler korunur; `down -v` verileri de siler). 8080 ve 5433 portları boş olmalıdır. Harita zemini için internet gerekir.

### Hazır imajla (derlemeden)

Pipeline'ın yayınladığı imaj indirilir, bilgisayarda derleme yapılmaz:

```powershell
docker compose -f docker-compose.yml -f docker-compose.ghcr.yml up
```

### Sorun çıkarsa

| Belirti | Çözüm |
|---|---|
| `Cannot connect to the Docker daemon` veya `docker` komutu bulunamıyor | Docker Desktop açık değil. Açın ve sağ alttaki balina simgesi durulana kadar bekleyin. |
| `port is already allocated` | 8080 veya 5433 portunu başka bir program kullanıyor. O programı kapatın ya da `docker ps` ile görünen eski konteynerleri durdurun. |
| `bind: An attempt was made to access a socket in a way forbidden by its access permissions` | Windows bu portu kendine ayırmış (Hyper-V / WSL); `netsh interface ipv4 show excludedportrange protocol=tcp` listesinde görünür. **Bilgisayarı yeniden başlatmak** genellikle çözer. |
| Sayfa açılıyor ama giriş yapılamıyor | Uygulama hâlâ başlıyor olabilir; terminalde `Started CasFmsApplication` satırını bekleyin. Parola `Test1234!` (büyük T, sonda ünlem). |
| Harita gri veya boş | Harita karoları internetten gelir; bağlantıyı kontrol edin. Uygulamanın geri kalanı internetsiz çalışır. |
| Baştan başlamak | `docker compose down -v` (veritabanı silinir; sonraki açılışta örnek verilerle yeniden kurulur). |

## Testleri çalıştırma

Gerekenler: **JDK 21** ve **Docker Desktop**; E2E için ayrıca Google Chrome. Maven kurmak gerekmez (`mvnw.cmd` indirir). Her blok proje klasöründe başlar; JDK yolu farklıysa ilk satır düzeltilir.

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"

# Unit testler (veritabanı gerekmez)
cd backend; .\mvnw.cmd test; cd ..

# Unit + integration testler, kapsam raporu ve kalite kapısı
docker compose up -d --wait db
cd backend; .\mvnw.cmd verify; cd ..

# E2E (Selenium): ayrı ortamda, 8081 ve 5434 portlarında
docker compose -p casfms-e2e -f docker-compose.yml -f docker-compose.e2e.yml up -d --build --wait
cd backend; .\mvnw.cmd -Pe2e verify; cd ..
docker compose -p casfms-e2e -f docker-compose.yml -f docker-compose.e2e.yml down -v

# AI Agent: kendi testleri, sonra Gemini'yi çağırmadan deneme (anahtar gerekmez; önce backend'de verify çalışmış olmalı)
cd agent; .\mvnw.cmd package; cd ..
& "$env:JAVA_HOME\bin\java.exe" -jar agent\target\agent.jar --dry-run
```

Kapsam raporu `backend/target/site/jacoco-merged/index.html` dosyasına yazılır. Test ayarları, IntelliJ ve geliştirme modu: [docs/gelistirme.md](docs/gelistirme.md).

## Test ve kapsam özeti

- **[raporlar/testler.md](raporlar/testler.md)**: test türü başına sayı, sonuç, süre ve kapsam
- [raporlar/kapsam/index.html](raporlar/kapsam/index.html): satır satır kapsam raporu (tarayıcıda açılır)
- [raporlar/README.md](raporlar/README.md): bütün raporların listesi

`raporlar/` klasörü test çıktılarından üretilir ve yalnızca teslim zip'inde bulunur. GitHub'da aynı bilgiler her pipeline çalışmasının özet sayfasındadır.

## CI/CD pipeline

Her `main` push'unda altı aşama sırayla koşar; **biri kalırsa sonrakiler koşmaz**, hatalı sürüm yayınlanamaz:

1. **Derleme:** frontend ve backend
2. **Unit testler**
3. **Integration testler** ve kalite kapısı (kapsam sınırın altındaysa pipeline durur)
4. **E2E testler:** tam uygulama Docker'da, Selenium ile
5. **AI Agent:** kapsanmamış koda test yazar, insan incelemesi için pull request açar
6. **Deploy:** Docker imajını GitHub Container Registry'ye yayınlar

```mermaid
flowchart TD
    T(["push (main) / pull request / elle çalıştırma"]) --> B["1. Derleme"]
    B -->|jar| U["2. Unit testler"]
    U -->|unit kapsam verisi| I["3. Integration testler"]
    I --> K{"Kalite kapısı"}
    K -->|geçti| E["4. E2E testler (Selenium)"]
    K -->|kapsam sınırın altında| X(["Pipeline durur"])
    E --> A1

    subgraph AG["5. AI Agent testleri"]
        A1["Agent'ın kendi testleri"] --> A2{"main'de mi, açık agent PR'ı yok mu?"}
        A2 -->|evet| A3["Agent: en fazla 2 hedef, Gemini"]
        A2 -->|hayır| A7["Özet tablo"]
        A3 -->|"0: tamam"| A5{"Test eklendi mi?"}
        A3 -->|"2: Gemini'ye ulaşılamadı"| A4["::warning::"] --> A5
        A5 -->|evet| A6["ai-agent/RUN_ID dalı ve PR"] --> A7
        A5 -->|hayır| A7
    end

    A1 -->|test kaldı| X
    A3 -->|"1: hata"| X
    A6 -.-> H(["İnsan incelemesi"])
    A7 --> P{"main'e push mu?"}
    P -->|evet| D["6. Deploy (Docker imajı)"]
    P -->|hayır| S(["Deploy atlanır"])
    D --> G[("ghcr.io")]
```

- Çalışmalar: [GitHub Actions](https://github.com/Baki187/cas-fms-web/actions/workflows/pipeline.yml)
- Tanım: [.github/workflows/pipeline.yml](.github/workflows/pipeline.yml) · Ayrıntı: [docs/pipeline.md](docs/pipeline.md)

**Neden Jenkins değil, GitHub Actions?** Jenkins için sürekli açık bir sunucu kurmak, güncellemek ve dışarıdan erişilir tutmak gerekir. GitHub Actions kodla aynı yerde çalışır: kurulum istemez, her çalışma temiz bir makinede başlar ve sonuçlar depoyu açan herkes tarafından görülebilir. Pull request, gizli anahtar ve imaj deposu (GHCR) desteği de hazır gelir. Kavramlar aynıdır: Jenkins'teki `Jenkinsfile`, stage ve agent'ın karşılığı burada `pipeline.yml`, job ve runner'dır.

## AI Agent

Agent, testlerin çalıştırmadığı kodu JaCoCo raporundan bulur, bu kod için Gemini'ye unit test yazdırır, testi derleyip çalıştırır ve geçerse ekler. Tehlikeli ifade içeren kod çalıştırılmadan reddedilir; bir şey doğrulamayan zayıf testler geri çevrilir.

**Son kararı insan verir:** Pipeline'da üretilen testler `main`'e doğrudan yazılmaz, pull request olarak gelir. İnceleme kararları [agent/reports/history.md](agent/reports/history.md), reddedilen testler ve gerekçeleri [agent/reports/rejected/](agent/reports/rejected/) içindedir.

Akış, güvenlik önlemleri ve sınırlar: [docs/ai-agent.md](docs/ai-agent.md)

## Gereksinim izlenebilirliği

Her gereksinimin bir numarası vardır (`REQ-CALC-07` gibi) ve testler bu numarayı etiket olarak taşır. Hangi gereksinimi hangi testin doğruladığı: **[docs/izlenebilirlik.md](docs/izlenebilirlik.md)**. Gereksinimlerin kendisi: [docs/gereksinimler.md](docs/gereksinimler.md).

## Klasör yapısı

| Klasör / dosya | İçerik |
|---|---|
| `backend/` | Spring Boot uygulaması ve testleri (`calc` hesaplama motoru, `route` rota algoritması) |
| `backend/src/test/java/com/casfms/` | Unit (`*Test`), integration (`*IT`), Selenium (`e2e/`), AI Agent'ın yazdıkları (`aigen/`) |
| `frontend/` | React arayüzü |
| `agent/` | AI Agent (ayrı Maven projesi) ve raporları |
| `docs/` | Gereksinimler, pipeline, AI Agent, izlenebilirlik, [yol haritası](docs/ROADMAP.md) |
| `raporlar/` | Test, kapsam ve pipeline raporları (yalnızca teslim zip'inde) |
| `scripts/` | Pipeline özeti, izlenebilirlik matrisi, teslim paketi |
| `.github/workflows/` | Pipeline tanımı |
| `Dockerfile`, `docker-compose*.yml` | Uygulama, E2E ortamı ve hazır imaj |

## Lisanslar ve kaynaklar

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

Altlık karoları © [OpenStreetMap katkıcıları](https://www.openstreetmap.org/copyright) (ODbL); atıf haritanın sağ altında gösterilir. Harita kütüphanesi: [Leaflet](https://leafletjs.com/) (BSD-2-Clause) ve react-leaflet. Karolar `tile.openstreetmap.org` adresinden alınır ([kullanım politikası](https://operations.osmfoundation.org/policies/tiles/)); harita için internet gerekir.

### Harici yükler

Harici yüklerin 3D şekilleri gerçek ürün modelleri değildir; uygulama kodunda üretilen genel geometrilerdir.
