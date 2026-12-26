# Ret gerekçesi: GlobalExceptionHandlerAiGenTest

| | |
|---|---|
| Karar | insan incelemesinde reddedildi |
| İnceleme türü | insan incelemesi |
| İnceleme tarihi | 2026-12-26 |
| Üretildiği çalıştırma | 2026-12-26 18:58, `gemini-3.5-flash-lite` |
| Hedef | `com.casfms.exception.GlobalExceptionHandler` |
| Kod | `GlobalExceptionHandlerAiGenTest-20261226-1858.java` (4 test, hepsi geçiyordu) |

Testler çalışıyordu ama zayıf bulundu:

- **(a) Test adı ile doğrulama uyuşmuyor.** Adlar "uygun mesaj döndürmelidir" diyor, doğrulamalar yalnızca durum kodu ve `isNotNull`. Model ilk denemede olmayan `body.getMessage()` metodunu kullandı; derleme hatası alınca doğru adı (`message()`) bulmak yerine içerik kontrolünü sildi.
- **(b) Dal kapsamı değişmedi** (%57,14 → %57,14). Eksik dallar `protected` metotlarda (`handleHttpMessageNotReadable`, `handleExceptionInternal`). Farklı paketteki test bunları doğrudan çağıramadı ve model bu dallardan vazgeçti.
- **(c) Kullanılmayan alan.** `mockMvc` oluşturulmuş ama hiçbir testte kullanılmamış.

Test kod tabanından çıkarıldıktan sonra `mvnw verify` yeniden çalıştırıldı: geçti, kapsam çalıştırma öncesindeki değerlere döndü (satır %97,24, dal %90,51).
