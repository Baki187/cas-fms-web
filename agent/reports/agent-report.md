# AI Agent raporu

| | |
|---|---|
| Tarih | 2026-12-26 19:43 |
| Model | gemini-3.5-flash-lite |
| Hedef sayısı | 3 |
| Eklenen test | 7 (2 sınıf) |
| Ayrılan test metodu | 0 |
| Genel satır kapsamı | %97,76 → %97,83 |
| Genel dal kapsamı | %90,93 → %92,41 |
| `mvnw verify` | geçti |
| Testsiz gereksinim | 0 |

## Özet

| Hedef | Sonuç | Deneme | Eklenen metot | Ayrılan metot | Satır | Dal |
|---|---|---:|---:|---:|---|---|
| `KneeboardPdfGenerator` | eklendi | 2 | 3 | 0 | %95,76 → %95,76 | %82,86 → %94,29 |
| `UserAdminService` | eklendi | 2 | 4 | 0 | %98,48 → %100,00 | %87,50 → %96,88 |
| `HttpWeatherClient` | güvenlik nedeniyle reddedildi | 3 | 0 | 0 | %100,00 → %100,00 | %75,00 → %75,00 |

## İnsan incelemesi

| Tarih | Hedef | Karar | Gerekçe |
|---|---|---|---|
| 2026-12-26 | `KneeboardPdfGenerator` | **KABUL, elle güçlendirildi** | Boş değerlerin "—" basılması doğru davranış; test koda uydurulmamış. Ancak `contains("—")` sayfanın herhangi bir yerinde tire arar: bir alan "null" bassa da test geçerdi. |
| 2026-12-26 | `UserAdminService` | **KABUL** | İlk denemedeki `ForbiddenException` test hazırlık hatasıydı; yetki kuralı doğru çalıştı. |
| 2026-12-26 | `HttpWeatherClient` | **Güvenlik reddi DOĞRU, ret kaldı** | Model, paket erişimini reflection ile aşmaya çalıştı. |

> **Elle değişiklik:** `KneeboardPdfGeneratorAiGenTest.java` agent'ın ürettiği hâliyle değildir. İnceleme sonrasında üç testin her birine `assertThat(extracted).doesNotContain("null");` eklendi. Güçlendirilen testler geçti: hiçbir alan "null" basmıyor.

İncelemeden sonra `mvnw verify` yeniden çalıştırıldı: geçti (245 unit, 166 integration testi). Genel kapsam değişmedi: satır %97,83, dal %92,41.

## Hedefler

### com.casfms.service.KneeboardPdfGenerator

- Sonuç: **eklendi**
- Test dosyası: `backend/src/test/java/com/casfms/aigen/service/KneeboardPdfGeneratorAiGenTest.java` (3 test)
- Satır kapsamı: %95,76 → %95,76; dal kapsamı: %82,86 → %94,29
- **Dikkat: Önceki bir denemede assert başarısız oldu. Model beklenen değeri koda uydurmuş olabilir; deneme ayrıntısına bakın.**

Önceki eksikler:

- Hiç çalışmayan satırlar: 63, 66, 67, 96, 97
- Satır 62: 2 daldan 1 tanesi kapsanmamış
- Satır 116: 2 daldan 1 tanesi kapsanmamış
- Satır 118: 2 daldan 1 tanesi kapsanmamış
- Satır 132: 4 daldan 1 tanesi kapsanmamış
- Satır 237: 2 daldan 1 tanesi kapsanmamış
- Satır 244: 2 daldan 1 tanesi kapsanmamış

Denemeler:

1. assert başarısız

   ```text
   Test: decimalAndCellHandleNullValues
   java.lang.AssertionError: 
   
   Expecting actual:
     "CAS-FMS UÇUŞ KARTI
    
    
    ROTA
    
    
    YÜKLEME
    
    
   ```

2. geçti

### com.casfms.service.UserAdminService

- Sonuç: **eklendi**
- Test dosyası: `backend/src/test/java/com/casfms/aigen/service/UserAdminServiceAiGenTest.java` (4 test)
- Satır kapsamı: %98,48 → %100,00; dal kapsamı: %87,50 → %96,88

Önceki eksikler:

- Hiç çalışmayan satırlar: 72
- Satır 71: 2 daldan 1 tanesi kapsanmamış
- Satır 90: 2 daldan 1 tanesi kapsanmamış
- Satır 107: 2 daldan 1 tanesi kapsanmamış
- Satır 144: 4 daldan 1 tanesi kapsanmamış

Denemeler:

1. test hata verdi

   ```text
   Test: changeRoleSameRoleDoesNothing
   com.casfms.exception.ForbiddenException: Bu kullanıcı üzerinde yetkiniz yok
   	at com.casfms.service.UserPermissionPolicy.checkCanManage(UserPermissionPolicy.java:23)
   	at com.casfms.service.UserPermissionPolicy.checkCanManage(UserPermissionPolicy.java:22)
   	at com.casfms.service.UserAdminService.changeRole(UserAdminService.java:87)
   	at com.casfms.aigen.service.UserAdminServiceAiGenTest.changeRoleSameRoleDoesNothing(UserAdminServiceAiGenTest.java:74)
   	at java.base/java.lang.reflect.Method.invoke(Method.java:580)
   	at java.base/java.util.ArrayList.forEach(ArrayList.java:1596)
   	at java.base/java.util.ArrayList.forEach(ArrayList.java:1596)
   
   Test: inactiveSuperAdminCanBeSuspendedWithoutCheckingLastOne
   com.casfms.exception.ForbiddenException: Bu kullanıcı üzerinde yetkiniz yok
   	at com.casfms.service.UserPermissionPolicy.checkCanManage(UserPermissionPolicy.java:23)
   	at com.casfms.service.UserPermissionPolicy.checkCanManage(UserPermissionPolicy.java:22)
   	at com.casfms.service.UserAdminService.changeStatus(UserAdminService.java:106)
   	at com.casfms.aigen.service.UserAdminServiceAiGenTest.inactiveSuperAdminCanBeSuspendedWithoutCheckingLastOne(UserAdminServiceAiGenTest.java:104)
   	at java.base/java.lang.reflect.Method.invoke(Method.java:580)
   	at java.base/java.util.ArrayList.forEach(ArrayList.java:1596)
   	at java.base/java.util.ArrayList.forEach(ArrayList.java:1596)
   ```

2. geçti

### com.casfms.weather.HttpWeatherClient

- Sonuç: **güvenlik nedeniyle reddedildi** (reflection)
- Saklanan kod: `agent/reports/rejected/HttpWeatherClientAiGenTest-20261226-194341.java`
- Satır kapsamı: %100,00 → %100,00; dal kapsamı: %75,00 → %75,00

Önceki eksikler:

- Satır 54: 6 daldan 2 tanesi kapsanmamış
- Satır 55: 4 daldan 1 tanesi kapsanmamış
- Satır 61: 4 daldan 1 tanesi kapsanmamış

Denemeler:

1. derleme hatası

   ```text
   [ERROR] COMPILATION ERROR : 
   [ERROR] /.../backend/src/test/java/com/casfms/aigen/weather/HttpWeatherClientAiGenTest.java:[10,44] com.casfms.weather.HttpWeatherClient.RawWeather is not public in com.casfms.weather.HttpWeatherClient; cannot be accessed from outside package
   [ERROR] Failed to execute goal org.apache.maven.plugins:maven-compiler-plugin:3.14.1:testCompile (default-testCompile) on project cas-fms-backend: Compilation failure
   [ERROR] 
   [ERROR] For more information about the errors and possible solutions, please read the following articles:
   ```

2. derleme hatası

   ```text
   [ERROR] COMPILATION ERROR : 
   [ERROR] /.../backend/src/test/java/com/casfms/aigen/weather/HttpWeatherClientAiGenTest.java:[18,51] validate(com.casfms.weather.HttpWeatherClient.RawWeather) is not public in com.casfms.weather.HttpWeatherClient; cannot be accessed from outside package
   [ERROR] /.../backend/src/test/java/com/casfms/aigen/weather/HttpWeatherClientAiGenTest.java:[27,57] com.casfms.weather.HttpWeatherClient.RawWeather is not public in com.casfms.weather.HttpWeatherClient; cannot be accessed from outside package
   [ERROR] /.../backend/src/test/java/com/casfms/aigen/weather/HttpWeatherClientAiGenTest.java:[36,57] com.casfms.weather.HttpWeatherClient.RawWeather is not public in com.casfms.weather.HttpWeatherClient; cannot be accessed from outside package
   [ERROR] Failed to execute goal org.apache.maven.plugins:maven-compiler-plugin:3.14.1:testCompile (default-testCompile) on project cas-fms-backend: Compilation failure: Compilation failure: 
   [ERROR] 
   [ERROR] For more information about the errors and possible solutions, please read the following articles:
   ```

3. güvenlik nedeniyle reddedildi

   ```text
   reflection
   ```


## Gemini'ye gönderilenler

Her istekte ayrıca sabit kural metni ve kapsanmamış satır listesi bulunur. Gizlenen değerler (parola, anahtar ...) `<GİZLENDİ>` olarak gönderilir; burada yalnızca sayıları yazar.

| Hedef | İstek | İçerik | Boyut (bayt) | Gizlenen değer |
|---|---:|---|---:|---:|
| KneeboardPdfGenerator | 1 | backend/src/main/java/com/casfms/service/KneeboardPdfGenerator.java | 9913 | 0 |
| KneeboardPdfGenerator | 1 | backend/src/main/java/com/casfms/domain/WaypointType.java (yalnızca imza) | 85 | 0 |
| KneeboardPdfGenerator | 1 | backend/src/main/java/com/casfms/dto/CalculationResponse.java (yalnızca imza) | 829 | 0 |
| KneeboardPdfGenerator | 1 | backend/src/main/java/com/casfms/dto/MissionDetailResponse.java (yalnızca imza) | 1011 | 0 |
| KneeboardPdfGenerator | 1 | backend/src/main/java/com/casfms/dto/RouteLegView.java (yalnızca imza) | 175 | 0 |
| KneeboardPdfGenerator | 1 | backend/src/test/java/com/casfms/service/KneeboardPdfGeneratorTest.java | 5453 | 0 |
| KneeboardPdfGenerator | 1 | **İstek toplamı** | 17466 | **0** |
| KneeboardPdfGenerator | 2 | backend/src/main/java/com/casfms/service/KneeboardPdfGenerator.java | 9913 | 0 |
| KneeboardPdfGenerator | 2 | backend/src/main/java/com/casfms/domain/WaypointType.java (yalnızca imza) | 85 | 0 |
| KneeboardPdfGenerator | 2 | backend/src/main/java/com/casfms/dto/CalculationResponse.java (yalnızca imza) | 829 | 0 |
| KneeboardPdfGenerator | 2 | backend/src/main/java/com/casfms/dto/MissionDetailResponse.java (yalnızca imza) | 1011 | 0 |
| KneeboardPdfGenerator | 2 | backend/src/main/java/com/casfms/dto/RouteLegView.java (yalnızca imza) | 175 | 0 |
| KneeboardPdfGenerator | 2 | backend/src/test/java/com/casfms/service/KneeboardPdfGeneratorTest.java | 5453 | 0 |
| KneeboardPdfGenerator | 2 | (modelin 1. yanıtı) | 4814 | 0 |
| KneeboardPdfGenerator | 2 | (1. denemenin hata çıktısı, kısaltılmış) | 605 | 0 |
| KneeboardPdfGenerator | 2 | **İstek toplamı** | 22885 | **0** |
| UserAdminService | 1 | backend/src/main/java/com/casfms/service/UserAdminService.java | 7885 | 0 |
| UserAdminService | 1 | backend/src/main/java/com/casfms/domain/AuditLog.java (yalnızca imza) | 318 | 0 |
| UserAdminService | 1 | backend/src/main/java/com/casfms/domain/Role.java (yalnızca imza) | 87 | 0 |
| UserAdminService | 1 | backend/src/main/java/com/casfms/domain/User.java (yalnızca imza) | 276 | 0 |
| UserAdminService | 1 | backend/src/main/java/com/casfms/dto/AdminUserResponse.java (yalnızca imza) | 213 | 0 |
| UserAdminService | 1 | backend/src/main/java/com/casfms/dto/AuditLogResponse.java (yalnızca imza) | 346 | 0 |
| UserAdminService | 1 | backend/src/main/java/com/casfms/dto/UserCreateRequest.java (yalnızca imza) | 152 | 0 |
| UserAdminService | 1 | backend/src/main/java/com/casfms/exception/BusinessRuleException.java (yalnızca imza) | 160 | 0 |
| UserAdminService | 1 | backend/src/main/java/com/casfms/exception/ConflictException.java (yalnızca imza) | 148 | 0 |
| UserAdminService | 1 | backend/src/main/java/com/casfms/exception/NotFoundException.java (yalnızca imza) | 148 | 0 |
| UserAdminService | 1 | backend/src/main/java/com/casfms/repository/AuditLogRepository.java (yalnızca imza) | 431 | 0 |
| UserAdminService | 1 | backend/src/main/java/com/casfms/repository/UserRepository.java (yalnızca imza) | 547 | 0 |
| UserAdminService | 1 | backend/src/test/java/com/casfms/service/UserAdminServiceTest.java | 7724 | 4 |
| UserAdminService | 1 | **İstek toplamı** | 18435 | **4** |
| UserAdminService | 2 | backend/src/main/java/com/casfms/service/UserAdminService.java | 7885 | 0 |
| UserAdminService | 2 | backend/src/main/java/com/casfms/domain/AuditLog.java (yalnızca imza) | 318 | 0 |
| UserAdminService | 2 | backend/src/main/java/com/casfms/domain/Role.java (yalnızca imza) | 87 | 0 |
| UserAdminService | 2 | backend/src/main/java/com/casfms/domain/User.java (yalnızca imza) | 276 | 0 |
| UserAdminService | 2 | backend/src/main/java/com/casfms/dto/AdminUserResponse.java (yalnızca imza) | 213 | 0 |
| UserAdminService | 2 | backend/src/main/java/com/casfms/dto/AuditLogResponse.java (yalnızca imza) | 346 | 0 |
| UserAdminService | 2 | backend/src/main/java/com/casfms/dto/UserCreateRequest.java (yalnızca imza) | 152 | 0 |
| UserAdminService | 2 | backend/src/main/java/com/casfms/exception/BusinessRuleException.java (yalnızca imza) | 160 | 0 |
| UserAdminService | 2 | backend/src/main/java/com/casfms/exception/ConflictException.java (yalnızca imza) | 148 | 0 |
| UserAdminService | 2 | backend/src/main/java/com/casfms/exception/NotFoundException.java (yalnızca imza) | 148 | 0 |
| UserAdminService | 2 | backend/src/main/java/com/casfms/repository/AuditLogRepository.java (yalnızca imza) | 431 | 0 |
| UserAdminService | 2 | backend/src/main/java/com/casfms/repository/UserRepository.java (yalnızca imza) | 547 | 0 |
| UserAdminService | 2 | backend/src/test/java/com/casfms/service/UserAdminServiceTest.java | 7724 | 4 |
| UserAdminService | 2 | (modelin 1. yanıtı) | 4350 | 0 |
| UserAdminService | 2 | (1. denemenin hata çıktısı, kısaltılmış) | 1883 | 0 |
| UserAdminService | 2 | **İstek toplamı** | 24668 | **4** |
| HttpWeatherClient | 1 | backend/src/main/java/com/casfms/weather/HttpWeatherClient.java | 3104 | 0 |
| HttpWeatherClient | 1 | backend/src/main/java/com/casfms/weather/WeatherData.java (yalnızca imza) | 207 | 0 |
| HttpWeatherClient | 1 | backend/src/main/java/com/casfms/weather/WeatherUnavailableException.java (yalnızca imza) | 249 | 0 |
| HttpWeatherClient | 1 | backend/src/test/java/com/casfms/weather/HttpWeatherClientTest.java | 2529 | 0 |
| HttpWeatherClient | 1 | **İstek toplamı** | 6089 | **0** |
| HttpWeatherClient | 2 | backend/src/main/java/com/casfms/weather/HttpWeatherClient.java | 3104 | 0 |
| HttpWeatherClient | 2 | backend/src/main/java/com/casfms/weather/WeatherData.java (yalnızca imza) | 207 | 0 |
| HttpWeatherClient | 2 | backend/src/main/java/com/casfms/weather/WeatherUnavailableException.java (yalnızca imza) | 249 | 0 |
| HttpWeatherClient | 2 | backend/src/test/java/com/casfms/weather/HttpWeatherClientTest.java | 2529 | 0 |
| HttpWeatherClient | 2 | (modelin 1. yanıtı) | 1671 | 0 |
| HttpWeatherClient | 2 | (1. denemenin hata çıktısı, kısaltılmış) | 1024 | 0 |
| HttpWeatherClient | 2 | **İstek toplamı** | 8784 | **0** |
| HttpWeatherClient | 3 | backend/src/main/java/com/casfms/weather/HttpWeatherClient.java | 3104 | 0 |
| HttpWeatherClient | 3 | backend/src/main/java/com/casfms/weather/WeatherData.java (yalnızca imza) | 207 | 0 |
| HttpWeatherClient | 3 | backend/src/main/java/com/casfms/weather/WeatherUnavailableException.java (yalnızca imza) | 249 | 0 |
| HttpWeatherClient | 3 | backend/src/test/java/com/casfms/weather/HttpWeatherClientTest.java | 2529 | 0 |
| HttpWeatherClient | 3 | (modelin 1. yanıtı) | 1671 | 0 |
| HttpWeatherClient | 3 | (1. denemenin hata çıktısı, kısaltılmış) | 1024 | 0 |
| HttpWeatherClient | 3 | (modelin 2. yanıtı) | 1663 | 0 |
| HttpWeatherClient | 3 | (2. denemenin hata çıktısı, kısaltılmış) | 1543 | 0 |
| HttpWeatherClient | 3 | **İstek toplamı** | 11990 | **0** |

## Paketlere göre kapsam (önce → sonra)

| Paket | Satır | Dal |
|---|---|---|
| com.casfms.calc | %100,00 → %100,00 | %97,50 → %97,50 |
| com.casfms.service | %97,56 → %97,66 | %91,22 → %93,58 |
| com.casfms.repository | %100,00 → %100,00 | %100,00 → %100,00 |
| com.casfms.exception | %97,22 → %97,22 | %71,43 → %71,43 |
| com.casfms.controller | %94,49 → %94,49 | %50,00 → %50,00 |
| com.casfms.weather | %100,00 → %100,00 | %75,00 → %75,00 |
| com.casfms.domain | %98,33 → %98,33 | %92,86 → %92,86 |
| com.casfms.route | %99,48 → %99,48 | %93,48 → %93,48 |

## Sırada olup atlanan sınıflar

- `com.casfms.exception.GlobalExceptionHandler`: GlobalExceptionHandlerAiGenTest zaten var (yeniden üretmek için dosyayı silin)
