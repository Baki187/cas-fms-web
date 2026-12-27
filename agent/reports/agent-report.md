# AI Agent raporu

| | |
|---|---|
| Tarih | 2026-12-27 09:11 |
| Model | gemini-3.5-flash-lite |
| Hedef sayısı | 2 |
| Eklenen test | 7 (2 sınıf) |
| Ayrılan test metodu | 0 |
| Genel satır kapsamı | %97,83 → %98,23 |
| Genel dal kapsamı | %92,62 → %93,46 |
| `mvnw verify` | geçti |
| Testsiz gereksinim | 0 |

## Özet

| Hedef | Sonuç | Deneme | Eklenen metot | Ayrılan metot | Satır | Dal |
|---|---|---:|---:|---:|---|---|
| `RoutePlanner` | eklendi | 2 | 2 | 0 | %98,00 → %100,00 | %88,46 → %96,15 |
| `RoutePathJson` | eklendi | 1 | 5 | 0 | %44,44 → %100,00 | %50,00 → %100,00 |

## İnsan incelemesi

[PR #1](https://github.com/Baki187/cas-fms-web/pull/1) birleştirildikten sonra yapıldı.

| Tarih | Hedef | Karar | Gerekçe |
|---|---|---|---|
| 2026-12-27 | `RoutePlanner` | **KABUL** | Yalnızca girdi doğrulamasını test ediyor; rota hesabına dokunmuyor. |
| 2026-12-27 | `RoutePathJson` | **KISMEN KABUL, elle güçlendirildi** | Hata ve boş girdi testleri iyi. `shouldWriteLegsSuccessfully` ve `shouldReadJsonSuccessfully` totoloji: `ObjectMapper` taklit edilmiş, taklidin döndürdüğü değer doğrulanıyordu; gerçek serileştirme hiç test edilmiyordu. |
| 2026-12-27 | `UserAdminService` (2026-12-26 çalıştırmasından) | **Yeniden incelendi, elle güçlendirildi** | `inactiveSuperAdminCanBeSuspendedWithoutCheckingLastOne` 2026-12-26'da incelenmeden kabul edilmişti; totoloji denetimi yakaladı. Kullanıcı baştan pasifti ve test yalnızca yine pasif olduğuna bakıyordu: servis yanlış davransa da geçerdi. |

> **Elle değişiklik:** `RoutePathJsonAiGenTest.java` agent'ın ürettiği hâliyle değildir. İki totoloji testi, Spring'in yapılandırmasıyla kurulan gerçek `ObjectMapper` kullanan gidiş-dönüş testleriyle değiştirildi: `writtenLegsAreReadBackUnchanged` ve `documentedJsonIsReadAndWrittenBackUnchanged`. Diğer üç test aynen kaldı. Yeni testler uygulama kodu değişmeden geçti.

> **Elle değişiklik:** `UserAdminServiceAiGenTest.inactiveSuperAdminCanBeSuspendedWithoutCheckingLastOne` artık son aktif süper yönetici sorgusunun, denetim kaydının ve oturum sonlandırmanın hiç çağrılmadığını `verify(..., never())` ile doğruluyor; `@DisplayName` buna göre düzeltildi. Servis kodunun bir kopyasında `changeStatus` içindeki `if (target.isActive() != active)` koşulu kaldırılınca test kırıldı (beklenmeyen denetim kaydı). Yalnızca `checkNotLastSuperAdmin` içindeki `isActive()` koşulu kaldırılınca kırılmadı: bu senaryoda akış oraya ulaşmıyor. Kullanıcı aktifken kontrolün çağrıldığını `UserAdminServiceTest.lastSuperAdminCannotBeSuspended` zaten doğruluyor.

> **Not (2026-12-27):** Koşul silme denemesi (mutasyon) korumasız bir koşul buldu; 2 test eklendi. Koşul: `checkNotLastSuperAdmin` içindeki `isActive()`. Elle yazılan testler (REQ-USER-05): `UserAdminServiceTest.suspendedSuperAdminCanBeActivated` ve `suspendedSuperAdminCanBeDemoted`. Koşul servisin bir kopyasında silinince ikisi de kırıldı.

İncelemeden sonra `mvnw verify` yeniden çalıştırıldı: geçti (256 unit, 166 integration testi). Genel kapsam: satır %98,23 (değişmedi), dal %93,46 → %93,67.

## Hedefler

### com.casfms.route.RoutePlanner

- Sonuç: **eklendi**
- Test dosyası: `backend/src/test/java/com/casfms/aigen/route/RoutePlannerAiGenTest.java` (2 test)
- Satır kapsamı: %98,00 → %100,00; dal kapsamı: %88,46 → %96,15
- **Dikkat: Önceki bir denemede assert başarısız oldu. Model beklenen değeri koda uydurmuş olabilir; deneme ayrıntısına bakın.**
- **Dikkat: Hesaplama/rota testi: beklenen değerleri Baki onaylamalı (test oracle kuralı).**

Önceki eksikler:

- Hiç çalışmayan satırlar: 78
- Satır 74: 4 daldan 1 tanesi kapsanmamış
- Satır 77: 2 daldan 1 tanesi kapsanmamış
- Satır 91: 6 daldan 1 tanesi kapsanmamış

Denemeler:

1. assert başarısız

   ```text
   Test: pointNullThrowsException
   org.opentest4j.AssertionFailedError: Unexpected exception type thrown, expected: <java.lang.IllegalArgumentException> but was: <java.lang.NullPointerException>
   	at org.junit.jupiter.api.AssertionFailureBuilder.build(AssertionFailureBuilder.java:151)
   	at org.junit.jupiter.api.AssertThrows.assertThrows(AssertThrows.java:67)
   	at org.junit.jupiter.api.AssertThrows.assertThrows(AssertThrows.java:35)
   	at org.junit.jupiter.api.Assertions.assertThrows(Assertions.java:3128)
   	at com.casfms.aigen.route.RoutePlannerAiGenTest.pointNullThrowsException(RoutePlannerAiGenTest.java:35)
   	at java.base/java.lang.reflect.Method.invoke(Method.java:580)
   	at java.base/java.util.ArrayList.forEach(ArrayList.java:1596)
   	at java.base/java.util.ArrayList.forEach(ArrayList.java:1596)
   Caused by: java.lang.NullPointerException
   	at java.base/java.util.Objects.requireNonNull(Objects.java:233)
   	at java.base/java.util.ImmutableCollections$List12.<init>(ImmutableCollections.java:571)
   ```

2. geçti

### com.casfms.service.RoutePathJson

- Sonuç: **eklendi**
- Test dosyası: `backend/src/test/java/com/casfms/aigen/service/RoutePathJsonAiGenTest.java` (5 test)
- Satır kapsamı: %44,44 → %100,00; dal kapsamı: %50,00 → %100,00

Önceki eksikler:

- Hiç çalışmayan satırlar: 27, 28, 34, 38, 39
- Satır 33: 4 daldan 2 tanesi kapsanmamış

Denemeler:

1. geçti

## Gemini'ye gönderilenler

Her istekte ayrıca sabit kural metni ve kapsanmamış satır listesi bulunur. Gizlenen değerler (parola, anahtar ...) `<GİZLENDİ>` olarak gönderilir; burada yalnızca sayıları yazar.

| Hedef | İstek | İçerik | Boyut (bayt) | Gizlenen değer |
|---|---:|---|---:|---:|
| RoutePlanner | 1 | backend/src/main/java/com/casfms/route/RoutePlanner.java | 3798 | 0 |
| RoutePlanner | 1 | backend/src/main/java/com/casfms/route/LocalProjection.java → PlanePoint (yalnızca imza) | 96 | 0 |
| RoutePlanner | 1 | backend/src/main/java/com/casfms/route/CircularZone.java (yalnızca imza) | 98 | 0 |
| RoutePlanner | 1 | backend/src/main/java/com/casfms/route/GeoPoint.java (yalnızca imza) | 80 | 0 |
| RoutePlanner | 1 | backend/src/main/java/com/casfms/route/PlaneZone.java (yalnızca imza) | 99 | 0 |
| RoutePlanner | 1 | backend/src/main/java/com/casfms/route/RouteFailure.java (yalnızca imza) | 162 | 0 |
| RoutePlanner | 1 | backend/src/main/java/com/casfms/route/RouteLeg.java (yalnızca imza) | 122 | 0 |
| RoutePlanner | 1 | backend/src/main/java/com/casfms/route/RouteResult.java (yalnızca imza) | 142 | 0 |
| RoutePlanner | 1 | backend/src/test/java/com/casfms/route/RoutePlannerTest.java | 10158 | 0 |
| RoutePlanner | 1 | **İstek toplamı** | 14755 | **0** |
| RoutePlanner | 2 | backend/src/main/java/com/casfms/route/RoutePlanner.java | 3798 | 0 |
| RoutePlanner | 2 | backend/src/main/java/com/casfms/route/LocalProjection.java → PlanePoint (yalnızca imza) | 96 | 0 |
| RoutePlanner | 2 | backend/src/main/java/com/casfms/route/CircularZone.java (yalnızca imza) | 98 | 0 |
| RoutePlanner | 2 | backend/src/main/java/com/casfms/route/GeoPoint.java (yalnızca imza) | 80 | 0 |
| RoutePlanner | 2 | backend/src/main/java/com/casfms/route/PlaneZone.java (yalnızca imza) | 99 | 0 |
| RoutePlanner | 2 | backend/src/main/java/com/casfms/route/RouteFailure.java (yalnızca imza) | 162 | 0 |
| RoutePlanner | 2 | backend/src/main/java/com/casfms/route/RouteLeg.java (yalnızca imza) | 122 | 0 |
| RoutePlanner | 2 | backend/src/main/java/com/casfms/route/RouteResult.java (yalnızca imza) | 142 | 0 |
| RoutePlanner | 2 | backend/src/test/java/com/casfms/route/RoutePlannerTest.java | 10158 | 0 |
| RoutePlanner | 2 | (modelin 1. yanıtı) | 1481 | 0 |
| RoutePlanner | 2 | (1. denemenin hata çıktısı, kısaltılmış) | 1462 | 0 |
| RoutePlanner | 2 | **İstek toplamı** | 17698 | **0** |
| RoutePathJson | 1 | backend/src/main/java/com/casfms/service/RoutePathJson.java | 1268 | 0 |
| RoutePathJson | 1 | backend/src/main/java/com/casfms/dto/RouteLegView.java (yalnızca imza) | 175 | 0 |
| RoutePathJson | 1 | **İstek toplamı** | 1443 | **0** |

## Paketlere göre kapsam (önce → sonra)

| Paket | Satır | Dal |
|---|---|---|
| com.casfms.calc | %100,00 → %100,00 | %97,50 → %97,50 |
| com.casfms.service | %97,66 → %98,17 | %93,92 → %94,59 |
| com.casfms.repository | %100,00 → %100,00 | %100,00 → %100,00 |
| com.casfms.exception | %97,22 → %97,22 | %71,43 → %71,43 |
| com.casfms.controller | %94,49 → %94,49 | %50,00 → %50,00 |
| com.casfms.weather | %100,00 → %100,00 | %75,00 → %75,00 |
| com.casfms.domain | %98,33 → %98,33 | %92,86 → %92,86 |
| com.casfms.route | %99,48 → %100,00 | %93,48 → %95,65 |

## Sırada olup atlanan sınıflar

- `com.casfms.exception.GlobalExceptionHandler`: GlobalExceptionHandlerAiGenTest zaten var (yeniden üretmek için dosyayı silin)
- `com.casfms.weather.HttpWeatherClient`: önceki ret nedeniyle atlandı: rejected/HttpWeatherClientAiGenTest-20261226-194341.java (yeniden denemek için --retry-rejected)
- `com.casfms.route.GridPathFinder`: sınıf public değil, aigen paketinden erişilemez
