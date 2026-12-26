# CI/CD Pipeline

Tanım: [`.github/workflows/pipeline.yml`](../.github/workflows/pipeline.yml) · Çalışmalar: [Actions sekmesi](https://github.com/Baki187/cas-fms-web/actions/workflows/pipeline.yml)

Pipeline altı aşamadan oluşur. Her aşama ayrı bir job'dır ve `needs` ile bir öncekine bağlıdır: **bir aşama kalırsa sonrakilerin hiçbiri koşmaz.** Hatalı bir sürüm bu yüzden deploy aşamasına ulaşamaz.

```mermaid
flowchart TD
    T(["push (main) / pull request / elle çalıştırma"]) --> B["1. Derleme"]
    B -->|jar| U["2. Unit testler"]
    U -->|unit kapsam verisi| I["3. Integration testler"]
    I --> K{"Kalite kapısı"}
    K -->|geçti| E["4. E2E testler (Selenium)"]
    K -->|kapsam sınırın altında| X(["Pipeline durur"])
    E --> A["5. AI Agent testleri (yer tutucu)"]
    A --> P{"main'e push mu?"}
    P -->|evet| D["6. Deploy (Docker imajı)"]
    P -->|hayır| S(["Deploy atlanır"])
    D --> G[("ghcr.io")]
```

Kalite kapısı ayrı bir job değil, 3. aşamanın son kontrol adımıdır. Diyagramda yalnızca kapının durdurması gösterildi; diğer aşamalarda da hata pipeline'ı aynı şekilde durdurur.

## Ne zaman çalışır

| Olay | Aşamalar |
|---|---|
| `main` dalına push | 1–6 |
| `main` dalına açılan pull request | 1–5 (deploy atlanır) |
| Actions → **Run workflow** (elle) | 1–5 (deploy atlanır) |

Aynı dalda yeni bir çalışma başlarsa süren eski çalışma iptal edilir (`concurrency`).

## Aşamalar

| Aşama | Ne yapar | Neyi kontrol eder | Başarısız olursa |
|---|---|---|---|
| **1. Derleme** | Frontend'i (`npm ci`, `npm run build`) ve backend'i testsiz paketler | TypeScript, Java ve test kodu derleniyor mu | Hiçbir test koşmaz |
| **2. Unit testler** | Yalnızca `*Test.java` (Surefire); veritabanı yok | Hesaplama motoru, rota algoritması, Mockito'lu servis testleri | Integration ve sonrası koşmaz |
| **3. Integration testler** | PostgreSQL 16 ile yalnızca `*IT.java` (Failsafe); unit kapsam verisiyle birleştirip rapor üretir | Controller → service → veritabanı akışı, güvenlik ve **kalite kapısı** | E2E ve sonrası koşmaz; test kalırsa kapı adımı da çalışmaz |
| **4. E2E testler (Selenium)** | Tam uygulamayı Docker ile kurar, `*E2ETest.java` testlerini headless Chrome'da koşar | Kullanıcı senaryoları | Ekran görüntüleri ve uygulama logları saklanır, deploy yapılmaz. Ortam her durumda kapatılır |
| **5. AI Agent testleri** | Şimdilik yer tutucu | — | — |
| **6. Deploy (Docker imajı)** | İmajı derler, GitHub Container Registry'ye yayınlar | İmaj üretiliyor ve yükleniyor mu | `latest` önceki sürümde kalır |

### Kalite kapısı

Unit ve integration testlerinin **birleşik** kapsamına bakar. Sınırlar `backend/pom.xml` içindedir:

| Kapsam | Satır en az | Dal en az | pom.xml ayarı |
|---|---:|---:|---|
| Genel | %92 | — | `jacoco.line.minimum` |
| `calc` ve `route` paketlerinin her biri | %95 | %90 | `jacoco.core.line.minimum`, `jacoco.core.branch.minimum` |

### Deploy

İmaj adı `ghcr.io/baki187/cas-fms-web` (ad küçük harf olmak zorundadır). İki etiket yayınlanır:

- `latest`: son başarılı `main` sürümü
- commit SHA'sı: o commit'in imajı; belirli bir sürüme dönmek için

Paket yazma izni (`packages: write`) yalnızca bu job'dadır, diğerleri depoyu yalnızca okuyabilir. Ayrı bir parola tanımlanmaz; GitHub'ın her çalışma için ürettiği geçici `GITHUB_TOKEN` kullanılır.

## Sonuçlar nerede

**Özet tablolar:** Çalışmanın *Summary* sayfasında, aşama grafiğinin altında. Test ve kapsam sayılarını `scripts/pipeline-ozet.mjs`, Surefire, Failsafe ve JaCoCo raporlarından okur. Yerelde testlerden sonra da çalışır: `node scripts/pipeline-ozet.mjs unit` (veya `integration`, `e2e`).

**Artifact'ler:** Aynı sayfanın altında.

| Artifact | Aşama | İçerik |
|---|---|---|
| `uygulama-jar` | 1 | Çalıştırılabilir jar (frontend içinde) |
| `jacoco-unit` | 2 | Unit kapsam verisi; 3. aşama indirir |
| `unit-test-raporlari` | 2 | Surefire raporları |
| `kapsam-raporu` | 3 | Birleşik JaCoCo raporu; `index.html` açılır |
| `integration-test-raporlari` | 3 | Failsafe raporları |
| `e2e-test-raporlari` | 4 | Selenium test raporları |
| `e2e-screenshots` | 4 | Yalnızca başarısızlıkta: kalan testlerin ekran görüntüleri |
| `e2e-loglari` | 4 | Yalnızca başarısızlıkta: uygulama ve veritabanı container logları, kalan testlerin tarayıcı konsolu |

## Teknik notlar

- **3. aşama neden `mvnw verify` değil?** `verify` unit testleri de yeniden koşardı. Bunun yerine integration adımları tek tek çağrılır; ayarları yine `pom.xml`'den gelir. Yerelde `mvnw.cmd verify` eskisi gibi hepsini koşar.
- **Jar nerede kullanılıyor?** 4. ve 6. aşamalar imajı `Dockerfile` ile kaynaktan derler; jar'ı kullanmazlar. Jar indirilebilir derleme çıktısıdır.
- **Önbellek:** Maven önbelleği `mvnw` çalıştıran 1–4. aşamalarda, npm önbelleği `npm` çalıştıran 1. aşamadadır. Docker derlemesi kendi içinde yalıtılmış olduğundan bunları kullanamaz.
- **Dış bağımlılık:** E2E testleri OpenStreetMap karolarının yüklenmesini beklemez. Karo sunucusu yavaşsa ekran görüntülerinde harita zemini boş görünebilir; testlerin sonucu değişmez.

## Kalite kapısı nasıl gösterilir

Birleşik satır kapsamı yaklaşık %97'dir; sınır geçici olarak %99'a çekilince kapı pipeline'ı durdurur. Deneme ayrı bir dalda yapılır, `main` etkilenmez.

1. Yeni dal aç:
   ```powershell
   git switch -c demo/kalite-kapisi
   ```
2. `backend/pom.xml` içinde sınırı yükselt:
   ```xml
   <jacoco.line.minimum>0.99</jacoco.line.minimum>
   ```
3. Commit'le ve gönder:
   ```powershell
   git commit -am "Demo: kapsam sınırı %99"
   git push -u origin demo/kalite-kapisi
   ```
4. Pipeline'ı başlat: Actions → **CAS-FMS Pipeline** → **Run workflow** → dal olarak `demo/kalite-kapisi`.
5. Beklenen sonuç:
   - 1 ve 2 yeşil; 3 kırmızı. İçinde testler yeşil, yalnızca **Kalite kapısı** adımı kırmızıdır.
   - 4, 5 ve 6 gri (atlandı).
   - Özet tabloda testlerin hepsi başarılı, "Kalite kapısı: ❌ Kaldı".
   - Adımın logunda: `lines covered ratio is 0.97, but expected minimum is 0.99`
6. Temizle:
   ```powershell
   git switch main
   git branch -D demo/kalite-kapisi
   git push origin --delete demo/kalite-kapisi
   ```

Yerelde, dosya değiştirmeden birkaç saniyede (önce bir kez `.\mvnw.cmd verify` çalışmış olmalı):

```powershell
cd backend
.\mvnw.cmd jacoco:check@kalite-kapisi "-Djacoco.line.minimum=0.99"
```
