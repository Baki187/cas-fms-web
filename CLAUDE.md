# CAS-FMS — Proje Kuralları

CAS-FMS, taktik görev planlama ve muharebe yarıçapı (yakıt) hesaplama yapan bir web prototipidir. Yazılım Doğrulama ve Geçerleme dersi için geliştirilir: asıl amaç unit, Mockito, integration, Selenium ve AI Agent testleriyle bir CI/CD pipeline'ı kurmak; ikincil amaç gösterilebilir bir prototip.

**Ana kaynaklar:** `docs/ROADMAP.md` (stack, mimari, takvim) ve `docs/gereksinimler.md` (REQ numaraları, formüller). Bir karar verirken önce bunlara bak.

## Stack
- **Backend** (`backend/`): Java 21, Spring Boot 3, Maven Wrapper · Spring Web, Data JPA, Validation · Spring Security (session tabanlı, 4 rol, BCrypt, JWT yok) · PostgreSQL + Flyway · springdoc-openapi · OpenPDF · Lombok
- **Frontend** (`frontend/`): React + TypeScript + Vite · React Three Fiber + drei · react-leaflet + OpenStreetMap · Tailwind CSS. Build çıktısı Spring Boot `static/` içine kopyalanır → tek adres `http://localhost:8080`
- **Veritabanı:** yerelde `docker-compose.yml` ile PostgreSQL 16 (servis `db`, host portu 5433): `casfms` geliştirme, `casfms_test` integration testleri; CI'da GitHub Actions `services: postgres` (Testcontainers yok)
- **AI Agent** (`agent/`): ayrı Maven projesi, düz Java 21 + `jackson-databind`; `java.net.http.HttpClient` ile Gemini REST çağrısı (aşağıda "AI Agent")
- **CI/CD:** GitHub Actions (aşağıda "CI/CD pipeline"); deploy Docker imajı → GitHub Container Registry. Canlı yayın (Render + Neon) henüz yok
- **Docker:** kökteki `Dockerfile` (Node → Maven → JRE) tam uygulamayı üretir; `docker compose up --build` = `db` + `app`
- **Test ayrımı:** `*Test.java` = unit (Surefire), `*IT.java` = integration (Failsafe), `*E2ETest.java` = Selenium (ayrı profil)

## Tema (frontend)
Askeri, sade, yüksek kontrastlı; gereksiz animasyon yok. Renkler `frontend/src/index.css` içindeki `@theme` bloğunda (Tailwind sınıfları: `bg-bg`, `bg-panel`, `border-line`, `text-fg`, `text-muted`, `text-ok`, `text-warn`, `text-danger`, `text-action`). Renk bir anlam taşır, süs için kullanılmaz; ayrıntı `docs/ui-plan.md`:
- Zemin `#10161d`, panel `#18212b`, panel içi alan (`bg-inset`) `#222e3a`, ayırıcı çizgi `#33424f`
- Yeşil `ok` `#4ade80` = geçerli / UYGUN · amber `warn` `#ffb224` = dikkat · kırmızı `danger` `#ff6b61` = hata / UYGUN DEĞİL / silme · camgöbeği `action` `#38d6f5` = tıklanabilir öğe · macenta `route` `#ff5cf4` = yalnızca hesaplanmış rota
- Yazı tipi Barlow, başlık ve butonlarda Barlow Semi Condensed (`font-display`); sayılarda eşit genişlikli rakam (`num` sınıfı). En küçük yazı 13 px (`text-small`)
- Metinler cümle düzeninde ("Uçak tipleri", "Harici yük ekle"); CSS ile büyük harfe çevirme yok. Bir görünümde tek birincil buton
- Ortak parçalar `frontend/src/components/ui/` içinde (Button, Panel, Field, Notice, Tabs, Readout…); ikonlar `lucide-react`. Sayfalarda hex renk yazılmaz
- **Sayı biçimi** (`frontend/src/utils/format.ts`): tablolarda birim sütun başlığındadır ("Ağırlık (lb)"), hücrede yalnızca sayı; tablo dışında birim değerin yanındadır. Ağırlık ve yakıt tr-TR binlik ayraçlı tam sayı + " lb" (`27.450 lb`); yakıt akışı `3.240 lb/saat`; mesafe 1 ondalık + " NM" (`108,9 NM`); hız tam sayı + " kt"; drag index tam sayı. Değer yoksa `—`.
- Görev durumları: DRAFT "Taslak", PENDING_REVIEW "İncelemede", APPROVED "Onaylandı", REVISION_REQUESTED "Revizyon İstendi". Nokta tipleri: BASE "Üs", IP "Giriş Noktası", TARGET "Görev Noktası".

## Komutlar (Windows / PowerShell)
```powershell
docker compose up -d db                   # geliştirme: yalnızca PostgreSQL (localhost:5433)
docker compose up --build                 # tam uygulama container'da (8080 portunu tutar)
node scripts/izlenebilirlik.mjs           # docs/izlenebilirlik.md'yi yeniden üretir
powershell -ExecutionPolicy Bypass -File scripts\teslim-paketi.ps1   # teslim\CAS-FMS-<tarih>.zip (commit'li dosyalar + raporlar; -Deneme: commit'siz deneme)

# E2E ortamı (app 8081, db 5434, ayrı volume; geliştirme ortamına dokunmaz)
docker compose -p casfms-e2e -f docker-compose.yml -f docker-compose.e2e.yml up -d --build --wait
docker compose -p casfms-e2e -f docker-compose.yml -f docker-compose.e2e.yml down -v   # kapatır, verisini siler

cd frontend; npm install                  # ilk kurulum
npm run build                             # çıktı → backend/src/main/resources/static (git'e girmez)
npm run dev                               # http://localhost:5173, /api → 8080 proxy

cd backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\mvnw.cmd spring-boot:run                # http://localhost:8080
.\mvnw.cmd test                           # yalnızca unit testler (*Test.java)
.\mvnw.cmd verify                         # unit + integration (*IT.java) + kapsam kapısı, Postgres gerekir
.\mvnw.cmd -Pe2e verify                   # yalnızca Selenium testleri (*E2ETest.java), E2E ortamı açık olmalı

cd agent
.\mvnw.cmd package                        # agent testleri + target\agent.jar
& "$env:JAVA_HOME\bin\java.exe" -jar target\agent.jar --dry-run   # analiz ve istemler; Gemini çağrılmaz
```

## Test veritabanı ve kapsam
- Her `*IT` sınıfı `IntegrationTestBase`'i (veya `ApiTestSupport`'u) genişletir: `test` profili, `TEST_DB_URL` (varsayılan `localhost:5433/casfms_test`). Veritabanı her çalıştırmanın başında bir kez Flyway clean + migrate ile kurulur. Clean yalnızca bu profilde açıktır; adı `_test` ile bitmeyen veritabanında testler başlamaz.
- JaCoCo raporu (unit + integration birleşik): `backend/target/site/jacoco-merged/index.html` ve `jacoco.xml`.
- Kalite kapısı (`pom.xml`, `jacoco.*.minimum`): birleşik satır kapsamı **en az %92**; `calc` ve `route` paketlerinin her birinde satır **en az %95**, dal **en az %90**. Altında `verify` başarısız olur.
- Kapsam dışı: `dto` ve `config` paketleri, `CasFmsApplication`, `*Exception` sınıfları.
- Test veya REQ eklenince `node scripts/izlenebilirlik.mjs` çalıştırılır; `docs/izlenebilirlik.md` elle düzenlenmez.

## E2E testleri (Selenium)
- `backend/src/test/java/com/casfms/e2e/`: her sınıf `E2ETestBase`'i genişletir; tarayıcı her testte açılıp kapanır. Adres `E2E_BASE_URL` (varsayılan `http://localhost:8081`), görünür tarayıcı `E2E_HEADLESS=false`.
- Page Object Model: ekran başına `e2e/pages` altında bir sınıf. Testler `driver`'a dokunmaz; öğeler yalnızca `data-testid` ile bulunur (`byTestId`).
- Yalnızca `WebDriverWait`; `Thread.sleep` yasak. Sürücüyü Selenium Manager indirir, WebDriverManager eklenmez.
- Testler kendi verisini benzersiz adla oluşturur (`TestData`), sırası önemsizdir. Ortak durumu (duyuru, bakım modu, envanter sayıları) değiştiren test `@AfterEach`'te geri alır.
- Başarısız testin ekran görüntüsü: `backend/target/e2e-screenshots/`.

## CI/CD pipeline
`.github/workflows/pipeline.yml`, ayrıntı `docs/pipeline.md`. Altı job `needs` ile sırayla bağlıdır; biri kalırsa sonrakiler koşmaz:
1. Derleme → 2. Unit (Surefire) → 3. Integration (yalnızca Failsafe + birleşik kapsam + kalite kapısı) → 4. E2E (Docker + Selenium) → 5. AI Agent (kendi testleri; `main`'de test üretimi + PR) → 6. Deploy (`ghcr.io/baki187/cas-fms-web`, etiketler `latest` ve commit SHA'sı)
- Tetikleyici: `main`'e push, `main`'e pull request, elle çalıştırma. Deploy yalnızca `main`'e push'ta koşar; `packages: write` izni yalnızca onda; `contents`/`pull-requests: write` yalnızca 5. aşamada.
- 3. aşama `verify` yerine pom'daki execution id'lerini çağırır (`integration-verisi`, `birlestir`, `birlesik-rapor`, `kalite-kapisi`): **id değişirse pipeline.yml de değişmeli.**
- Özet tabloları `scripts/pipeline-ozet.mjs` rapor dosyalarından üretir; sayı elle yazılmaz.

## AI Agent
Kapsanmamış kodu `jacoco.xml`'den bulur, testini Gemini'ye yazdırır, dener, geçeni ekler. Ayrıntı `docs/ai-agent.md`.
- Pipeline'da yalnızca `main`'de (push, elle) çalışır, `--max-targets 2`; açık `ai-agent/...` PR'ı varken üretmez. Eklenen testler PR ile gelir, `main`'e doğrudan yazılmaz.
- Çıkış kodu `0` tamam, `1` hata (aşama kırmızı), `2` Gemini'ye ulaşılamadı (uyarı, aşama geçer): **kod değişirse pipeline.yml de değişmeli.**
- Modeller: `GEMINI_MODEL` (`gemini-3.5-flash-lite`), 5xx/zaman aşımında `GEMINI_FALLBACK_MODEL` (`gemini-3.1-flash-lite`). `rejected/` kaydı olan sınıf atlanır; `--retry-rejected` yeniden dener.
- Üretilen testler: `backend/src/test/java/com/casfms/aigen/<alt paket>/<Sınıf>AiGenTest.java`, `@Tag("AI-AGENT")`, REQ etiketi yok. Bu pakete elle test yazılmaz.
- LLM'e yalnızca hedef sınıf, eksik satır listesi, o sınıfın unit testi ve kullandığı DTO/entity/repository/record/enum/exception'ların imzaları (gövdesiz) gider. Yeni dosya türü göndermek için `ProjectFiles` izin listesi değişir: **önce sor.** Parola ve anahtarlar `SecretRedactor` ile gizlenir; testlere yeni demo parola eklenirse oradaki listeye de eklenir.
- Anahtar yalnızca `GEMINI_API_KEY` ortam değişkeninde; log'a, rapora, dosyaya yazılmaz. Gerçek çalıştırmayı Baki yapar; Claude Code yalnızca `--dry-run` kullanır (`--ping` de gerçek istektir).
- `agent/reports/` altındaki raporlar, `history.md` ve `rejected/` commit'lenir ve elle düzenlenmez (tek istisna: Baki'nin istediği insan incelemesi kaydı, adımları `docs/ai-agent.md`); `dry-run/` git dışıdır.

IDE: IntelliJ IDEA Ultimate. Paylaşılan run configuration'lar `.run/` klasöründe (Maven tipi backend, npm tipi frontend, JDK SDK adı "21"). Yeni bir çalıştırma ihtiyacı olursa oraya ekle.

## Demo kullanıcılar
Flyway V3 ve V7 ile gelir (ayrıntı: `docs/seed-data.md`). Hepsinin parolası **`Test1234!`**.

| Sicil no | Rol | Not |
|---|---|---|
| 900001 | SUPER_ADMIN | Süper Yönetici |
| 100001 | ADMIN | Sistem Yöneticisi |
| 200001 | PLANNER | Planlama Subayı Bir |
| 200002 | PLANNER | Planlama Subayı İki |
| 300001 | PILOT | Pilot Bir |
| 300002 | PILOT | Pilot İki |
| 300003 | PILOT | **Askıda** — giriş 403 "Hesap askıya alınmış" |

## Mimari Kurallar
1. Katmanlar: `controller → service → repository`. Controller'da iş mantığı yok.
2. **Hesaplama motoru saf Java'dır** (`calc` paketi): Spring, JPA, veritabanı bağımlılığı yok. Girdi: basit kayıt (record) nesneleri, çıktı: sonuç nesnesi. → Unit testlerin ana hedefi.
3. A\* rota algoritması da saf Java'dır (`route` paketi).
4. Hava durumu `WeatherClient` arayüzü arkasındadır → testte Mockito ile taklit edilir.
5. Entity'ler controller'dan dışarı verilmez; DTO kullanılır.
6. Kod isimleri İngilizce, arayüz metinleri Türkçe.
7. Arayüzdeki her test edilecek öğede `data-testid` bulunur (Selenium için). İsimlendirme (kebab-case; tam liste `docs/testid-listesi.md`):
   - Sayfa başlığı `page-title` · menü öğesi `nav-{anahtar}`
   - Form alanı `{kaynak}-form-{alan}` (ör. `munition-form-name`, `munition-form-weight-lb`) · alan hatası `{kaynak}-form-{alan}-error`
   - Buton `{kaynak}-{eylem}-button` (ör. `munition-add-button`, `munition-save-button`, `munition-cancel-button`)
   - Tablo `{kaynak}-table` · satır `{kaynak}-row-{id}` · satırdaki eylem `{kaynak}-{eylem}-{id}` (ör. `munition-delete-12`)
   - Genel hata `error-banner` · başarı bildirimi `toast` · onay penceresi `confirm-dialog`, `confirm-yes`, `confirm-no`
8. 3D sahne yalnızca görseldir; aynı bilgi her zaman yanındaki panelde metin olarak da bulunur.
9. Testler gereksinim numarasını taşır: `@Tag("REQ-CALC-07")` ve `@DisplayName("REQ-CALC-07: Rezerv yakıt en az 800 lb")`.
10. Kritik hesaplama testlerinin **beklenen değerlerini Baki belirler** (test oracle). Claude Code bu değerleri kendisi uydurmaz.

## Hata formatı ve HTTP kodları
Tüm `/api` hataları tek biçimdedir; `message` Türkçe ve kullanıcıya gösterilebilir olmalıdır. `fieldErrors` alan bazlı hata yoksa boş nesnedir.
```json
{"status": 409, "message": "Bu sicil numarası zaten kayıtlı", "fieldErrors": {}}
```

| Kod | Ne zaman | Kodda |
|---|---|---|
| 400 | Bean Validation hatası (`fieldErrors` dolu), okunamayan JSON, hatalı tipte değer | DTO anotasyonları; kuralı başka alana bağlıysa `InvalidFieldException` |
| 401 | Oturum yok, hatalı sicil no / parola | güvenlik filtresi, `BadCredentialsException` |
| 403 | Rol yetkisiz, CSRF hatalı, hesap askıda, hedef kullanıcı veya rol yetki dışında | güvenlik filtresi, `DisabledException`, `ForbiddenException` (`UserPermissionPolicy`) |
| 404 | Kayıt veya adres yok (istek gövdesinde verilen olmayan id dahil) | `NotFoundException` |
| 409 | Benzersizlik ihlali, bağlı kaydı olduğu için silinemiyor | `ConflictException` (`DataIntegrityViolationException` yalnızca yedek) |
| 422 | İstek biçimce doğru ama iş kuralına aykırı | `BusinessRuleException` |
| 503 | Bakım modu açık ve kullanıcı SUPER_ADMIN değil | `MaintenanceModeFilter`, girişte `MaintenanceException` |

- Kontroller serviste yapılır; controller'da `try/catch` yazılmaz, `GlobalExceptionHandler` çevirir.
- Beklenmeyen hata → 500 "Beklenmeyen bir hata oluştu"; stack trace yalnızca loglanır.
- Başarılı yanıtlar: oluşturma 201, silme 204, diğerleri 200.

## Çalışma Kuralları
- **Asla `git commit` veya `git push` yapma.** Değişiklikleri Baki Source Control'den inceleyip commit'ler.
- ROADMAP'te olmayan bir teknoloji, kütüphane veya araç eklemeden önce **sor**. Basitlik önceliklidir; derste işlenmeyen şeyler ek öğrenme yükü demektir.
- `calc` ve `route` testlerinin beklenen değerlerini **uydurma**: ya sor ya da gereksinimdeki formülden açıkça türet ve hesabı test içinde yorum olarak göster.
- Her görevin sonunda: neyi değiştirdiğini ve Baki'nin bunu nasıl doğrulayacağını adım adım yaz.
- Geliştirme ortamı **Windows**. Komut örneklerini Windows'a göre ver (`mvnw.cmd`, PowerShell). JDK 21: `C:\Program Files\Java\jdk-21`.
