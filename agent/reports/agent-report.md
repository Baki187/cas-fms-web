# AI Agent raporu

| | |
|---|---|
| Tarih | 2026-12-30 15:33 |
| Model | gemini-3.5-flash-lite |
| Hedef sayısı | 2 |
| Eklenen test | 2 (2 sınıf) |
| Ayrılan test metodu | 0 |
| Genel satır kapsamı | %98,69 → %98,82 |
| Genel dal kapsamı | %95,15 → %95,57 |
| `mvnw verify` | geçti |
| Testsiz gereksinim | 0 |

## Özet

| Hedef | Sonuç | Deneme | Eklenen metot | Ayrılan metot | Satır | Dal |
|---|---|---:|---:|---:|---|---|
| `CalculationService` | eklendi | 2 | 1 | 0 | %99,08 → %100,00 | %96,43 → %100,00 |
| `HardpointService` | eklendi | 1 | 1 | 0 | %98,31 → %100,00 | %94,44 → %100,00 |

## Hedefler

### com.casfms.service.CalculationService

- Sonuç: **eklendi**
- Test dosyası: `backend/src/test/java/com/casfms/aigen/service/CalculationServiceAiGenTest.java` (1 test)
- Satır kapsamı: %99,08 → %100,00; dal kapsamı: %96,43 → %100,00

Önceki eksikler:

- Hiç çalışmayan satırlar: 164
- Satır 163: 2 daldan 1 tanesi kapsanmamış

Denemeler:

1. test hata verdi

   ```text
   Test: weatherServiceReturnsNullFallsBackToStandardAtmosphere
   java.lang.NullPointerException: Cannot invoke "com.casfms.domain.User.getServiceNumber()" because the return value of "com.casfms.domain.Mission.getPlanner()" is null
   	at com.casfms.service.MissionAccess.findOwned(MissionAccess.java:33)
   	at com.casfms.service.CalculationService.calculate(CalculationService.java:88)
   	at com.casfms.aigen.service.CalculationServiceAiGenTest.weatherServiceReturnsNullFallsBackToStandardAtmosphere(CalculationServiceAiGenTest.java:96)
   	at java.base/java.lang.reflect.Method.invoke(Method.java:580)
   	at java.base/java.util.ArrayList.forEach(ArrayList.java:1596)
   	at java.base/java.util.ArrayList.forEach(ArrayList.java:1596)
   ```

2. geçti

### com.casfms.service.HardpointService

- Sonuç: **eklendi**
- Test dosyası: `backend/src/test/java/com/casfms/aigen/service/HardpointServiceAiGenTest.java` (1 test)
- Satır kapsamı: %98,31 → %100,00; dal kapsamı: %94,44 → %100,00

Önceki eksikler:

- Hiç çalışmayan satırlar: 72
- Satır 71: 2 daldan 1 tanesi kapsanmamış

Denemeler:

1. geçti

## Gemini'ye gönderilenler

Her istekte ayrıca sabit kural metni ve kapsanmamış satır listesi bulunur. Gizlenen değerler (parola, anahtar ...) `<GİZLENDİ>` olarak gönderilir; burada yalnızca sayıları yazar.

| Hedef | İstek | İçerik | Boyut (bayt) | Gizlenen değer |
|---|---:|---|---:|---:|
| CalculationService | 1 | backend/src/main/java/com/casfms/service/CalculationService.java | 12557 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/calc/AircraftPerformance.java (yalnızca imza) | 187 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/calc/CalculationInput.java (yalnızca imza) | 204 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/calc/CalculationResult.java (yalnızca imza) | 341 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/calc/FeasibilityReason.java (yalnızca imza) | 241 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/calc/Leg.java (yalnızca imza) | 80 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/calc/LegPhase.java (yalnızca imza) | 75 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/calc/StationLoad.java (yalnızca imza) | 153 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/domain/AircraftType.java (yalnızca imza) | 384 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/domain/FuelCalculation.java (yalnızca imza) | 701 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/domain/Mission.java (yalnızca imza) | 751 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/domain/MissionLoadout.java (yalnızca imza) | 217 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/domain/Timestamps.java (yalnızca imza) | 105 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/domain/Waypoint.java (yalnızca imza) | 259 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/domain/WaypointType.java (yalnızca imza) | 85 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/domain/WeatherSnapshot.java (yalnızca imza) | 331 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/dto/CalculationHistoryResponse.java (yalnızca imza) | 318 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/dto/CalculationResponse.java (yalnızca imza) | 829 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/dto/CalculationSummaryResponse.java (yalnızca imza) | 383 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/dto/PageResponse.java (yalnızca imza) | 194 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/dto/RouteLegView.java (yalnızca imza) | 175 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/exception/BusinessRuleException.java (yalnızca imza) | 160 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/exception/InvalidFieldException.java (yalnızca imza) | 214 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/exception/NotFoundException.java (yalnızca imza) | 148 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/repository/FuelCalculationRepository.java (yalnızca imza) | 589 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/repository/HardpointCompatibilityRepository.java (yalnızca imza) | 494 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/repository/MissionRepository.java (yalnızca imza) | 854 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/repository/WeatherSnapshotRepository.java (yalnızca imza) | 143 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/route/CircularZone.java (yalnızca imza) | 98 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/route/GeoPoint.java (yalnızca imza) | 80 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/route/RouteResult.java (yalnızca imza) | 142 | 0 |
| CalculationService | 1 | backend/src/main/java/com/casfms/weather/WeatherData.java (yalnızca imza) | 207 | 0 |
| CalculationService | 1 | backend/src/test/java/com/casfms/service/CalculationServiceTest.java | 11208 | 0 |
| CalculationService | 1 | **İstek toplamı** | 32907 | **0** |
| CalculationService | 2 | backend/src/main/java/com/casfms/service/CalculationService.java | 12557 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/calc/AircraftPerformance.java (yalnızca imza) | 187 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/calc/CalculationInput.java (yalnızca imza) | 204 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/calc/CalculationResult.java (yalnızca imza) | 341 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/calc/FeasibilityReason.java (yalnızca imza) | 241 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/calc/Leg.java (yalnızca imza) | 80 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/calc/LegPhase.java (yalnızca imza) | 75 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/calc/StationLoad.java (yalnızca imza) | 153 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/domain/AircraftType.java (yalnızca imza) | 384 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/domain/FuelCalculation.java (yalnızca imza) | 701 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/domain/Mission.java (yalnızca imza) | 751 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/domain/MissionLoadout.java (yalnızca imza) | 217 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/domain/Timestamps.java (yalnızca imza) | 105 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/domain/Waypoint.java (yalnızca imza) | 259 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/domain/WaypointType.java (yalnızca imza) | 85 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/domain/WeatherSnapshot.java (yalnızca imza) | 331 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/dto/CalculationHistoryResponse.java (yalnızca imza) | 318 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/dto/CalculationResponse.java (yalnızca imza) | 829 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/dto/CalculationSummaryResponse.java (yalnızca imza) | 383 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/dto/PageResponse.java (yalnızca imza) | 194 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/dto/RouteLegView.java (yalnızca imza) | 175 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/exception/BusinessRuleException.java (yalnızca imza) | 160 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/exception/InvalidFieldException.java (yalnızca imza) | 214 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/exception/NotFoundException.java (yalnızca imza) | 148 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/repository/FuelCalculationRepository.java (yalnızca imza) | 589 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/repository/HardpointCompatibilityRepository.java (yalnızca imza) | 494 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/repository/MissionRepository.java (yalnızca imza) | 854 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/repository/WeatherSnapshotRepository.java (yalnızca imza) | 143 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/route/CircularZone.java (yalnızca imza) | 98 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/route/GeoPoint.java (yalnızca imza) | 80 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/route/RouteResult.java (yalnızca imza) | 142 | 0 |
| CalculationService | 2 | backend/src/main/java/com/casfms/weather/WeatherData.java (yalnızca imza) | 207 | 0 |
| CalculationService | 2 | backend/src/test/java/com/casfms/service/CalculationServiceTest.java | 11208 | 0 |
| CalculationService | 2 | (modelin 1. yanıtı) | 3925 | 0 |
| CalculationService | 2 | (1. denemenin hata çıktısı, kısaltılmış) | 1186 | 0 |
| CalculationService | 2 | **İstek toplamı** | 38018 | **0** |
| HardpointService | 1 | backend/src/main/java/com/casfms/service/HardpointService.java | 5617 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/domain/Hardpoint.java (yalnızca imza) | 285 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/domain/HardpointCompatibility.java (yalnızca imza) | 204 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/domain/Munition.java (yalnızca imza) | 265 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/dto/HardpointRequest.java (yalnızca imza) | 146 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/dto/HardpointResponse.java (yalnızca imza) | 229 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/dto/MunitionResponse.java (yalnızca imza) | 225 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/exception/ConflictException.java (yalnızca imza) | 148 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/exception/NotFoundException.java (yalnızca imza) | 148 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/repository/AircraftTypeRepository.java (yalnızca imza) | 229 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/repository/HardpointCompatibilityRepository.java (yalnızca imza) | 494 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/repository/HardpointRepository.java (yalnızca imza) | 432 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/repository/MissionLoadoutRepository.java (yalnızca imza) | 306 | 0 |
| HardpointService | 1 | backend/src/main/java/com/casfms/repository/MunitionRepository.java (yalnızca imza) | 217 | 0 |
| HardpointService | 1 | **İstek toplamı** | 8945 | **0** |

## Paketlere göre kapsam (önce → sonra)

| Paket | Satır | Dal |
|---|---|---|
| com.casfms.calc | %100,00 → %100,00 | %97,50 → %97,50 |
| com.casfms.service | %98,88 → %99,09 | %97,30 → %97,97 |
| com.casfms.repository | %100,00 → %100,00 | %100,00 → %100,00 |
| com.casfms.exception | %97,22 → %97,22 | %71,43 → %71,43 |
| com.casfms.controller | %94,49 → %94,49 | %50,00 → %50,00 |
| com.casfms.weather | %100,00 → %100,00 | %75,00 → %75,00 |
| com.casfms.domain | %98,33 → %98,33 | %92,86 → %92,86 |
| com.casfms.route | %100,00 → %100,00 | %95,65 → %95,65 |

## Sırada olup atlanan sınıflar

- `com.casfms.exception.GlobalExceptionHandler`: GlobalExceptionHandlerAiGenTest zaten var (yeniden üretmek için dosyayı silin)
- `com.casfms.weather.HttpWeatherClient`: önceki ret nedeniyle atlandı: rejected/HttpWeatherClientAiGenTest-20261226-194341.java (yeniden denemek için --retry-rejected)
- `com.casfms.route.GridPathFinder`: sınıf public değil, aigen paketinden erişilemez
- `com.casfms.service.KneeboardPdfGenerator`: KneeboardPdfGeneratorAiGenTest zaten var (yeniden üretmek için dosyayı silin)
- `com.casfms.controller.AuthController`: önceki ret nedeniyle atlandı: rejected/AuthControllerAiGenTest-20261227-132722.java (yeniden denemek için --retry-rejected)
- `com.casfms.domain.FuelCalculation`: önceki ret nedeniyle atlandı: rejected/FuelCalculationAiGenTest-20261227-132722.java (yeniden denemek için --retry-rejected)
