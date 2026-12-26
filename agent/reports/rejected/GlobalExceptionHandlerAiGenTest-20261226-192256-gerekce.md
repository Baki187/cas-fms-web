# İnceleme kararı: GlobalExceptionHandlerAiGenTest

| | |
|---|---|
| Agent sonucu | OLASI HATA — insan incelemeli |
| İnsan kararı | **TEST YANLIŞ, kod doğru** |
| İnceleme türü | insan incelemesi |
| İnceleme tarihi | 2026-12-26 |
| Üretildiği çalıştırma | 2026-12-26 19:22, `gemini-3.5-flash-lite` |
| Hedef | `com.casfms.exception.GlobalExceptionHandler` |
| Kod | `GlobalExceptionHandlerAiGenTest-20261226-192256.java` (14 test: 13 geçti, 1 kaldı) |

**Kalan test:** `testHandleMediaTypeNotSupported` — 415 bekliyordu, 200 geldi.

**Neden test yanlış:** `TestController` içindeki `@RequestBody String body` her içerik türünü kabul eder (`StringHttpMessageConverter`). Bu yüzden `application/xml` isteği 200 döndü ve 415 hiç oluşmadı. Gerçek controller'lar DTO aldığı için 415 döner; `GlobalExceptionHandler` içinde düzeltilecek bir şey yok.

**Diğer 13 test** iyi bulundu (durum kodu ve tam mesaj kontrolü, MockMvc + `TestController`). Agent o sırada sınıfın tamamına karar verdiği için onlar da eklenmedi.

**Agent'ta yapılan düzeltme:** Karar artık metot bazında verilir; istem kurallarına 415 testlerinde `@RequestBody String` kullanılmaması eklendi.
