# AI Agent modülü

JaCoCo raporundan kapsanmamış kodu bulur, testini Gemini'ye yazdırır, dener ve geçenleri kod tabanına ekler. Akış, güvenlik önlemleri ve raporlar: [docs/ai-agent.md](../docs/ai-agent.md).

Ayrı bir Maven projesidir: Java 21, `jackson-databind` ve test için JUnit 5. LLM çağrısı `java.net.http.HttpClient` iledir.

```powershell
cd agent
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\mvnw.cmd package      # testler + target\agent.jar
& "$env:JAVA_HOME\bin\java.exe" -jar target\agent.jar --dry-run   # Gemini'yi çağırmaz, anahtar gerekmez
& "$env:JAVA_HOME\bin\java.exe" -jar target\agent.jar --ping      # bağlantı ve anahtar denemesi; GEMINI_API_KEY gerekir
```

| Sınıf | Görevi |
|---|---|
| `AgentRunner` | Ana sınıf; seçenekler, akış ve çıkış kodları |
| `JacocoXmlParser`, `Coverage` | Kapsam raporunu okur |
| `TargetSelector` | Hedef sınıfları seçer |
| `ProjectFiles` | Dosya erişimi; LLM'e gidebilecek dosyaların izin listesi |
| `PromptBuilder` | İstemi oluşturur |
| `SignatureExtractor`, `JavaSource` | Hedefin kullandığı DTO, entity, repository, record, enum ve exception'ların imzalarını çıkarır |
| `SecretRedactor` | Gönderilecek metindeki parola ve anahtarları gizler |
| `GeminiClient` | Gemini REST çağrısı, zaman aşımı ve tekrar deneme |
| `FallbackClient` | Ana model yanıt vermezse yedek modele geçer |
| `CodeExtractor`, `CodeGuard` | Yanıttan kodu çıkarır, çalıştırmadan önce denetler |
| `WeakTestCheck` | Geçen ama içerik doğrulamayan testi bulur |
| `MethodSplitter` | Geçmeyen test metotlarını geçenlerden ayırır |
| `TestGenerator` | Üret → denetle → dene → düzelt döngüsü |
| `MavenRunner` | Backend'in Maven Wrapper'ını çağırır |
| `ReportWriter` | `reports/` altındaki raporlar |
