# AI Agent modülü — Faz 7'de geliştirilecek

Düz Java modülü; LLM'e `java.net.http.HttpClient` ile REST çağrısı yapar (ek kütüphane yok).
Sağlayıcı: Groq veya Gemini ücretsiz katman (anahtar GitHub Secret'ta). Yerelde alternatif: Ollama.

Görevleri (ROADMAP Bölüm 5 ve 6):
- Gereksinim analizi (çelişki raporu)
- Eksik test tespiti (testi olmayan REQ listesi)
- Keşif testi: ürettiği senaryoları API'de koşturup rapor
- Rapor pipeline'da `agent-report.md` olarak artifact'e eklenir; kritik bulguda pipeline durur.
