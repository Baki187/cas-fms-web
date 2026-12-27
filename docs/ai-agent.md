# AI Agent

Agent, testlerin çalıştırmadığı kodu JaCoCo raporundan bulur, bu kod için Gemini'ye unit test yazdırır, testi dener ve geçerse kod tabanına ekler. Her çalıştırmanın kaydı `agent/reports/` altında kalır. Commit yapmaz: yerelde eklenen testleri insan okur ve commit'ler, pipeline'da testler bir pull request olarak insan incelemesine sunulur.

Pipeline'ın 5. aşamasında `main`'e her push'ta çalışır: [pipeline.md](pipeline.md#ai-agent).

## Akış

```mermaid
flowchart TD
    J[("jacoco.xml")] --> A["Analiz: kapsanmamış satır ve dallar"]
    A --> H["Hedef seçimi: en çok dal kaçıran N sınıf"]
    H --> G["Üretim: Gemini test sınıfını yazar"]
    G --> S{"Güvenlik denetimi"}
    S -->|yasak ifade| R1["Güvenlik nedeniyle reddedildi"]
    S -->|temiz| D{"Yalnızca bu test çalıştırılır"}
    D -->|geçti| W{"Zayıf test denetimi"}
    W -->|güçlü| E["Kod tabanına eklenir"]
    W -->|ilk kez zayıf| G
    W -->|yine zayıf| R3
    D -->|kaldı, düzeltme hakkı var| G
    D -->|hakkı bitti, bazı metotlar geçti| M["Geçmeyen metotlar ayrılır, kalanlar yeniden çalıştırılır"]
    M -->|hepsi geçti| E
    M -->|geçmeyenler| R2
    D -->|hakkı bitti: assert| R2["OLASI HATA, insan incelemeli"]
    D -->|hakkı bitti: diğer hata| R3["Reddedildi"]
    E --> T{"En az bir test eklendi mi"}
    R1 --> T
    R2 --> T
    R3 --> T
    T -->|evet| V["mvnw verify: tüm testler ve kalite kapısı"]
    T -->|hayır, verify atlanır| P
    V --> P["Rapor: kapsam önce → sonra"]
```

1. **Analiz.** `backend/target/site/jacoco-merged/jacoco.xml` okunur; yoksa agent "önce mvnw verify çalıştırın" deyip durur. Testsiz gereksinim sayısı `docs/izlenebilirlik.md` dosyasından alınır.
2. **Hedef seçimi.** Sınıflar kaçırılan dal, eşitlikte kaçırılan satır sayısına göre sıralanır; ilk 3'ü seçilir (`--max-targets`). `dto`, `config`, `aigen` paketleri ve `CasFmsApplication` hedef olamaz. Şunlar da atlanır ve raporda nedeniyle yazılır:
   - `public` olmayan sınıf: üretilen test başka pakette olduğu için ona erişemez.
   - Üretilmiş testi zaten olan sınıf: kabul edilmiş testin üzerine yazılmaz. Yeniden ürettirmek için `...AiGenTest.java` silinir.
   - Üretilen testi daha önce reddedilen (güvenlik reddi, insan reddi ve OLASI HATA dahil) sınıf: "önceki ret nedeniyle atlandı". Kayıt `agent/reports/rejected/<Sınıf>AiGenTest-<zaman>.java` dosyasıdır; hangi çalıştırmadan kaldığı fark etmez. Yeniden denemek için `--retry-rejected`. `-ayrilan` (sınıfın kalanı eklendi) ve `-yarim` (Gemini yanıtı kesildi) ekli dosyalar ret sayılmaz.
3. **Üretim.** Test `com.casfms.aigen.<alt paket>.<Sınıf>AiGenTest` adıyla istenir (örnek: `com.casfms.service` → `com.casfms.aigen.service`).
4. **Güvenlik denetimi.** Aşağıda.
5. **Deneme.** Yalnızca o test sınıfı çalıştırılır. Kalırsa kısaltılmış hata çıktısı geri gönderilir; ilk üretimden sonra en fazla 2 düzeltme istenir. Geçen test ayrıca zayıf test denetiminden geçer (aşağıda). Düzeltmeler bitince hâlâ geçmeyen metot varsa metot ayırma yapılır (aşağıda).
6. **Ölçüm.** En az bir test eklendiyse sonda `mvnw verify` bir kez çalışır, yeni kapsam eskisiyle karşılaştırılır. Hiç test eklenmediyse atlanır; kod değişmediği için kapsam da aynıdır.

### Sonuçlar

| Sonuç | Anlamı |
|---|---|
| eklendi | Test geçti, `backend/src/test/java/com/casfms/aigen/` altında |
| reddedildi | Derlenen ve çalışan bir test üretilemedi veya test zayıf bulundu |
| güvenlik nedeniyle reddedildi | Yasaklı ifade bulundu; kod hiç derlenmedi |
| eklendi, N metot ayrıldı | Geçen metotlar eklendi; geçmeyenler `rejected/` altında OLASI HATA olarak insan kararı bekliyor |
| **OLASI HATA — insan incelemeli** | Sınıf eklenmedi: test çalıştı ama assert başarısız. Test mi yanlış, uygulama mı: kararı insan verir |
| üretilemedi (Gemini yanıtı kullanılamadı) | Yanıt yarım kaldı veya engellendi; sıradaki hedefe geçilir |
| üretilemedi (Gemini'ye ulaşılamadı) | Kota, sunucu hatası, zaman aşımı veya bağlantı sorunu; kalan hedefler denenmez |
| üretilemedi (Gemini isteği reddetti) | Geçersiz anahtar veya model; kalan hedefler denenmez |

Eklenen bir testin daha önceki denemesinde assert başarısız olduysa rapor bunu **Dikkat** notuyla belirtir: model beklenen değeri koda uydurmuş olabilir. `calc` ve `route` testlerinde de beklenen değerleri Baki'nin onaylaması gerektiği yazılır.

Eklenen test, hedefin eksik dallarından hiçbirini kapsamadıysa rapor "Dikkat: dal kapsamı artmadı" yazar.

### Metot ayırma

Tek bir hatalı metot, sınıftaki iyi testleri de kaybettirmemelidir. Son denemeden sonra (daha önce değil) `MethodSplitter` geçmeyen `@Test` metotlarını sınıftan çıkarır, kalan sınıf yeniden derlenip çalıştırılır:

- Kalanların hepsi geçerse sınıf eklenir. Ayrılan metotlar `rejected/<Sınıf>AiGenTest-<zaman>-ayrilan.java` dosyasına "OLASI HATA — insan incelemeli" notu ve hata çıktısıyla yazılır.
- Hiçbir metot geçmediyse, kalanlar yeniden çalıştırmada geçmezse, kalanlar zayıfsa veya hata bir test metoduna bağlanamıyorsa sınıf eklenmez.

Rapor, hedef başına eklenen ve ayrılan metot sayısını ve ayrılanların adlarını yazar. Yalnızca ayrılan metodun kullandığı yardımcı kod (ör. `TestController` içindeki bir adres) eklenen sınıfta kalabilir.

### Zayıf test denetimi

Geçen test, bir şey doğruladığı anlamına gelmez. `WeakTestCheck`, geçen testi şu iki durumda zayıf sayar:

- Bir `@Test` metodunda içerik doğrulaması yoktur: yalnızca "null değil" veya HTTP durum kodu kontrol edilmiştir.
- Düzeltmede doğrulama sayısı, önceki denemelerdeki en yüksek sayının altına inmiştir (derlenmeyen doğrulama silinmiştir).

Zayıf test gerekçesiyle bir kez geri gönderilir; yine zayıfsa reddedilir. Son denemede zayıf çıkarsa bir hak daha verilir, yani hedef başına en fazla 4 istek olur.

**Sınırı:** Denetim doğrulamanın varlığına bakar, doğruluğuna değil. Beklenen değerin anlamlı olup olmadığına ve test adının içerikle uyuşmasına insan karar verir.

### Olası totoloji uyarısı

`when(mock.x()).thenReturn(V)` yazıp yalnızca V'yi (veya V'nin bir parçasını) doğrulayan test, kodu değil taklidi test ediyor olabilir. `TautologyCheck` böyle başarı testlerini raporda "Dikkat: Olası totoloji" diye işaretler. **Test reddedilmez**, modele geri gönderilmez; kararı insan verir.

Şunlardan biri varsa uyarı yazılmaz: V'de geçmeyen bir beklenen değer, `verify`, beklenen hata (`assertThatThrownBy`, `assertThrows`), doğrulama yapan yardımcı metot.

**Sınırı:** Değerler adlarına ve yazılışlarına göre izlenir. Taklitten gelen nesneyi DTO'ya çeviren kodun testi de işaretlenebilir; bu test yine de anlamlı olabilir. Taklit `@BeforeEach` içinde veya yardımcı metotta kurulduysa uyarı çıkmaz.

### İnsan incelemesi

Kararlar `agent-report.md` içinde "İnsan incelemesi" bölümüne (tarih, hedef, karar, gerekçe) ve `history.md` sonuna yazılır. Kabul edilen test elle değiştirildiyse raporda açıkça belirtilir.

Agent'ın eklediği test incelemede reddedilirse: test `agent/reports/rejected/` altına `<Sınıf>AiGenTest-<yyyyMMdd-HHmmss>.java` adıyla taşınır (agent reddi bu addan tanır), yanına `...-gerekce.md` yazılır, `history.md` sonuna bir satır eklenir, `agent-report.md` ve `.json` içinde sonuç "insan incelemesinde reddedildi" yapılır. Ardından `mvnw verify` yeniden çalıştırılır; yoksa agent eski kapsam raporuna bakıp o satırları kapsanmış sanır.

Test pipeline'ın açtığı PR'dan geldiyse aynı adımlar PR dalında yapılır ve PR birleştirilir. PR yalnızca kapatılırsa ret kaydı oluşmaz: agent aynı sınıfı yeniden deneyebilir.

## Güvenlik

### Gemini'ye ne gider

| Gider | Gitmez |
|---|---|
| Hedef sınıfın kaynak kodu | Seed SQL, `application.yml`, `.env` |
| Kapsanmamış satır ve dal listesi | Servis, controller ve diğer sınıflar; `*IT` ve E2E testleri |
| Hedefin kullandığı DTO, entity, repository, record, enum ve exception'ların **imzaları** | Bu tiplerin metot gövdeleri, sabit değerleri, `@Query` metinleri, yorumları |
| Aynı sınıfın mevcut unit testi (stil örneği) | API anahtarı (yalnızca HTTP başlığında) |
| Düzeltmede: önceki yanıt ve hata çıktısı (en fazla 4000 karakter, yerel klasör adları çıkarılmış) | |

Dosyalar izin listesiyle okunur (`ProjectFiles.readForPrompt`): `backend/src/main/java` altındaki Java kaynakları ve `*Test.java` dışındaki her dosya hata verir. Her istekte gönderilen dosyalar ve boyutları rapora yazılır.

**İmzalar.** Model, `ErrorResponse` gibi tiplerin üyelerini tahmin etmesin diye `SignatureExtractor` alan adlarını/türlerini, public kurucu ve metot imzalarını çıkarır. Yalnızca hedefin doğrudan kullandığı tipler gider; her biri raporda "(yalnızca imza)" satırıdır.

**Gizleme.** Her dosya, imza ve hata çıktısı isteme girmeden önce `SecretRedactor` içinden geçer; şu değerler `<GİZLENDİ>` olur:

- adında password, parola, secret, token, apiKey veya key geçen değişken ve alanlara atanan (veya `setPassword("...")` gibi verilen) metinler
- testlerde kullanılan demo parolalar (`Test1234!` ve benzerleri), nerede geçerse geçsin
- `AIza` ile başlayan değerler (Google API anahtarı biçimi)

Rapora yalnızca gizlenen değer sayısı yazılır. Yeni bir demo parola eklenirse `SecretRedactor.KNOWN` listesine de eklenir.

> **Ücretsiz katman:** Google, ücretsiz katmanda gönderilen içeriği ürünlerini geliştirmek için kullanabilir ([fiyat sayfası](https://ai.google.dev/gemini-api/docs/pricing)). Gizli kalması gereken kodla çalıştırılmamalıdır. Bu projede veriler kurgusaldır; parola ve anahtar değerleri gönderilmeden önce gizlenir.

### Üretilen kod nasıl denetlenir

Kod diske yazılmadan önce `CodeGuard` içinden geçer. Yorum, boşluk veya unicode kaçışıyla gizleme denemeleri çözülür.

- **Hemen reddedilir:** `aigen` dışı paket, `System.exit`, `Runtime`, `ProcessBuilder`, dosya ve ağ erişimi, ortam değişkeni okuma, reflection ile alan değiştirme.
- **Düzeltmeye gönderilir:** `Thread.sleep`, Spring bağlamı, veritabanı, `@Disabled`, eksik `@Tag("AI-AGENT")` veya `@DisplayName`, assert içermeyen test, `REQ-` etiketi (izlenebilirlik matrisini insan yönetir).

Ek önlemler: Maven süreci `GEMINI_API_KEY` olmadan başlatılır, yani üretilen test anahtarı göremez. Kabul edilmeyen test, derlenmiş `.class` dosyasıyla birlikte silinir. Tek test en fazla 5, `verify` en fazla 20 dakika sürebilir.

**Sınırı:** Yasak liste her kötü niyetli kodu yakalayamaz ve testler yalıtılmış bir ortamda çalışmaz. Eklenen testler commit'ten önce okunmalıdır.

## Yerelde çalıştırma

Gerekenler: JDK 21, çalışan `db` container'ı, güncel kapsam raporu ve [Google AI Studio](https://aistudio.google.com/apikey) anahtarı. Komutlar repo kökünde:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
docker compose up -d db

# 1. Güncel kapsam raporu
cd backend; .\mvnw.cmd verify; cd ..

# 2. Agent'ı derle
cd agent; .\mvnw.cmd package; cd ..

# 3. Deneme: hedefleri gösterir, istemleri agent\reports\dry-run altına yazar; anahtar gerekmez
& "$env:JAVA_HOME\bin\java.exe" -jar agent\target\agent.jar --dry-run

# 4. Bağlantı denemesi ve gerçek çalıştırma (anahtar yalnızca bu pencerede kalır, komut geçmişine yazılmaz)
$gizli = Read-Host "Gemini anahtarı" -AsSecureString
$env:GEMINI_API_KEY = [System.Net.NetworkCredential]::new("", $gizli).Password
& "$env:JAVA_HOME\bin\java.exe" -jar agent\target\agent.jar --ping
& "$env:JAVA_HOME\bin\java.exe" -jar agent\target\agent.jar
Remove-Item Env:GEMINI_API_KEY

# 5. Test eklendiyse izlenebilirlik sayılarını yenile
node scripts/izlenebilirlik.mjs
```

| Ayar | Varsayılan | Anlamı |
|---|---|---|
| `--max-targets N` | 3 | Hedef sınıf sayısı; hedef başına en fazla 3 istek (zayıf test düzeltmesiyle 4) |
| `--retry-rejected` | — | Daha önce reddedilen sınıfları da hedef alır |
| `--dry-run` | — | Gemini'yi çağırmaz |
| `--ping` | — | Tek cümlelik istek gönderir, cevabı ve süresini yazar; proje kodu göndermez, tekrar denemez |
| `GEMINI_API_KEY` | — | Gerçek çalıştırmada ve `--ping` için zorunlu |
| `GEMINI_MODEL` | `gemini-3.5-flash-lite` | Ana model |
| `GEMINI_FALLBACK_MODEL` | `gemini-3.1-flash-lite` | Yedek model |
| `GEMINI_TIMEOUT_SECONDS` | 180 | Tek isteğin zaman aşımı (saniye); pipeline'da 90 |

Zaman aşımında, 429 (kota) ve 5xx (sunucu) yanıtlarında 20 ve 60 saniye beklenerek en fazla 2 kez tekrar denenir. Diğer hatalar (ör. geçersiz anahtar) tekrar denenmez.

**Yedek model:** Ana model bu tekrarlardan sonra da 5xx veya zaman aşımı verirse (ya da bağlantı kurulamazsa) yedek modele geçilir ve çalıştırmanın sonuna kadar onda kalınır. Kotada (429) geçilmez. İki model de hiç yanıt vermezse bu yaklaşık 20 dakika sürebilir. Raporun **Model** satırı hangisinin kullanıldığını yazar, ör. `gemini-3.5-flash-lite yanıt vermedi, gemini-3.1-flash-lite (yedek)`. `--ping` yalnızca ana modeli dener.

**Düşünme düzeyi:** `thinkingConfig.thinkingLevel = LOW`. Ana ve yedek modelin varsayılanı `minimal`'dir; `LOW` ikisinde de ve `gemini-3.8-flash`'ta desteklenir: [düşünme düzeyleri](https://ai.google.dev/gemini-api/docs/thinking).

Çıkış kodu: `0` tamamlandı; `1` hata (rapor veya anahtar yok, geçersiz anahtar/model, sondaki `mvnw verify` kaldı, `--ping` başarısız, beklenmeyen hata); `2` Gemini'ye ulaşılamadı. Reddedilen test veya olası hata çıkış kodunu değiştirmez; rapora yazılır.

## Raporlar

| Dosya (`agent/reports/`) | İçerik | Repoda |
|---|---|---|
| `agent-report.md` | Son çalıştırma: özet, hedefler, denemeler, gönderilen dosyalar, kapsam önce → sonra | evet |
| `agent-report.json` | Aynı veri, makine okunur (pipeline özeti için) | evet |
| `history.md` | Kalıcı kayıt: her çalıştırma sona bir satır ekler. Pipeline'da test eklenmeyen çalıştırmanın satırı repoya girmez, artifact'te kalır | evet |
| `rejected/` | Reddedilen test kodları, ayrılan metotlar, yarım kalan denemeler ve insan kararının gerekçeleri | evet |
| `dry-run/` | Gönderilecek istemler | hayır |

Maven'ın tam çıktıları `backend/target/ai-agent/*.log` dosyalarındadır.
