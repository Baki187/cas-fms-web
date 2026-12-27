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

Kalite kapısı ayrı bir job değil, 3. aşamanın son kontrol adımıdır. Diyagramda yalnızca kapının durdurması gösterildi; diğer aşamalarda da hata pipeline'ı aynı şekilde durdurur.

## Ne zaman çalışır

| Olay | Aşamalar |
|---|---|
| `main` dalına push | 1–6 |
| `main` dalına açılan pull request | 1–5 (5'te yalnızca agent'ın kendi testleri; deploy atlanır) |
| Actions → **Run workflow** (elle) | 1–5 (deploy atlanır; agent yalnızca dal `main` seçilirse çalışır) |

Aynı dalda yeni bir çalışma başlarsa süren eski çalışma iptal edilir (`concurrency`).

## Aşamalar

| Aşama | Ne yapar | Neyi kontrol eder | Başarısız olursa |
|---|---|---|---|
| **1. Derleme** | Frontend'i (`npm ci`, `npm run build`) ve backend'i testsiz paketler | TypeScript, Java ve test kodu derleniyor mu | Hiçbir test koşmaz |
| **2. Unit testler** | Yalnızca `*Test.java` (Surefire); veritabanı yok | Hesaplama motoru, rota algoritması, Mockito'lu servis testleri | Integration ve sonrası koşmaz |
| **3. Integration testler** | PostgreSQL 16 ile yalnızca `*IT.java` (Failsafe); unit kapsam verisiyle birleştirip rapor üretir | Controller → service → veritabanı akışı, güvenlik ve **kalite kapısı** | E2E ve sonrası koşmaz; test kalırsa kapı adımı da çalışmaz |
| **4. E2E testler (Selenium)** | Tam uygulamayı Docker ile kurar, `*E2ETest.java` testlerini headless Chrome'da koşar | Kullanıcı senaryoları | Ekran görüntüleri ve uygulama logları saklanır, deploy yapılmaz. Ortam her durumda kapatılır |
| **5. AI Agent testleri** | Agent'ın kendi testlerini koşar; `main`'de agent'ı çalıştırır, eklenen testler için PR açar | Agent sağlam mı, kapsanmamış koda test yazılabiliyor mu | Deploy yapılmaz. Gemini'ye ulaşılamaması hata sayılmaz |
| **6. Deploy (Docker imajı)** | İmajı derler, GitHub Container Registry'ye yayınlar | İmaj üretiliyor ve yükleniyor mu | `latest` önceki sürümde kalır |

### Kalite kapısı

Unit ve integration testlerinin **birleşik** kapsamına bakar. Sınırlar `backend/pom.xml` içindedir:

| Kapsam | Satır en az | Dal en az | pom.xml ayarı |
|---|---:|---:|---|
| Genel | %92 | — | `jacoco.line.minimum` |
| `calc` ve `route` paketlerinin her biri | %95 | %90 | `jacoco.core.line.minimum`, `jacoco.core.branch.minimum` |

### AI Agent

Agent'ın nasıl test ürettiği: [ai-agent.md](ai-agent.md). Burada yalnızca pipeline davranışı anlatılır.

**Kapsam raporu:** 3. aşamanın `kapsam-raporu` artifact'i indirilir; aynı commit için testler yeniden koşturulmaz. Agent test eklerse `mvnw verify`'ı bir kez kendisi çalıştırır; job'daki PostgreSQL bunun içindir.

**Çıkış koduna göre karar:**

| Kod | Anlamı | Aşama |
|---:|---|---|
| 0 | Tamamlandı (reddedilen test veya OLASI HATA olabilir; özete yazılır) | geçer |
| 2 | Gemini'ye ulaşılamadı: kota, 5xx, zaman aşımı, bağlantı. O ana kadar eklenen testler için PR yine açılır | `::warning::` ile geçer |
| 1 ve diğerleri | Agent çöktü, anahtar/model geçersiz veya eklenen testlerle `mvnw verify` kaldı | **kalır**, PR açılmaz |

**Yeni test üretilmeyen durumlar** (agent'ın kendi testleri yine koşar, aşama geçer):

- Pull request, `main` dışındaki dal, fork
- Açık bir `ai-agent/...` PR'ı var: `::notice::` ile bağlantısı yazılır
- Push, bir agent PR'ının birleştirilmesi: agent sonraki normal push'ta veya elle çalıştırmada devam eder

**Pull request:** Testler ve `agent/reports` değişiklikleri `ai-agent/<run_id>` dalına konur (yeniden çalıştırmada sonuna deneme sayısı eklenir). `main`'e doğrudan yazılmaz. GitHub, `GITHUB_TOKEN` ile açılan PR için pipeline başlatmaz; başlatmak için PR kapatılıp yeniden açılır.

**Ret kayıtları:** Test eklenmeyen çalıştırmada PR açılmadığı için o çalıştırmanın ret kayıtları repoya girmez. Bunlar GitHub önbelleğinde (`ai-agent-retler-...`) sonraki çalıştırmaya taşınır. Yeniden denemek için: **Run workflow** → "önceden reddedilen sınıfları yeniden dene". Önbellek 7 gün kullanılmazsa silinir; o durumda sınıf bir kez daha denenebilir.

**Güvenlik:**

- `GEMINI_API_KEY` yalnızca agent'ı çalıştıran adıma verilir.
- `contents: write` ve `pull-requests: write` yalnızca bu job'dadır. Yetkili `GITHUB_TOKEN` diske yazılmaz (`persist-credentials: false`), yalnızca PR'ları denetleyen ve açan adımlara verilir; üretilen test kodu onu göremez.

**Gereken depo ayarları:** Settings → Secrets and variables → Actions → `GEMINI_API_KEY`; Settings → Actions → General → "Allow GitHub Actions to create and approve pull requests".

### Deploy

İmaj adı `ghcr.io/baki187/cas-fms-web` (ad küçük harf olmak zorundadır). İki etiket yayınlanır:

- `latest`: son başarılı `main` sürümü
- commit SHA'sı: o commit'in imajı; belirli bir sürüme dönmek için

Paket yazma izni (`packages: write`) yalnızca bu job'dadır. 5. aşama dal ve PR açabilir, diğerleri depoyu yalnızca okuyabilir. Ayrı bir parola tanımlanmaz; GitHub'ın her çalışma için ürettiği geçici `GITHUB_TOKEN` kullanılır.

## Sonuçlar nerede

**Özet tablolar:** Çalışmanın *Summary* sayfasında, aşama grafiğinin altında. Test ve kapsam sayılarını `scripts/pipeline-ozet.mjs`, Surefire, Failsafe ve JaCoCo raporlarından, 5. aşamanınkileri `agent-report.json`'dan okur. Yerelde testlerden sonra da çalışır: `node scripts/pipeline-ozet.mjs unit` (veya `integration`, `e2e`).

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
| `ai-agent-raporu` | 5 | Yalnızca agent çalıştıysa: `agent-report.md`, `agent-report.json`, `rejected/` |

## Teknik notlar

- **3. aşama neden `mvnw verify` değil?** `verify` unit testleri de yeniden koşardı. Bunun yerine integration adımları tek tek çağrılır; ayarları yine `pom.xml`'den gelir. Yerelde `mvnw.cmd verify` eskisi gibi hepsini koşar.
- **Jar nerede kullanılıyor?** 4. ve 6. aşamalar imajı `Dockerfile` ile kaynaktan derler; jar'ı kullanmazlar. Jar indirilebilir derleme çıktısıdır.
- **Önbellek:** Maven önbelleği `mvnw` çalıştıran 1–5. aşamalarda, npm önbelleği `npm` çalıştıran 1. aşamadadır. Docker derlemesi kendi içinde yalıtılmış olduğundan bunları kullanamaz.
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
