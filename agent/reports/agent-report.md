# AI Agent raporu

| | |
|---|---|
| Tarih | 2026-12-27 11:12 |
| Model | gemini-3.5-flash-lite |
| Hedef sayısı | 2 |
| Eklenen test | 5 (2 sınıf) |
| Ayrılan test metodu | 0 |
| Genel satır kapsamı | %98,23 → %98,56 |
| Genel dal kapsamı | %93,67 → %94,51 |
| `mvnw verify` | geçti |
| Testsiz gereksinim | 0 |

## Özet

| Hedef | Sonuç | Deneme | Eklenen metot | Ayrılan metot | Satır | Dal |
|---|---|---:|---:|---:|---|---|
| `AircraftTypeService` | eklendi | 1 | 3 | 0 | %90,63 → %100,00 | %75,00 → %100,00 |
| `AircraftService` | eklendi | 1 | 2 | 0 | %92,31 → %100,00 | %66,67 → %100,00 |

## Hedefler

### com.casfms.service.AircraftTypeService

- Sonuç: **eklendi**
- Test dosyası: `backend/src/test/java/com/casfms/aigen/service/AircraftTypeServiceAiGenTest.java` (3 test)
- Satır kapsamı: %90,63 → %100,00; dal kapsamı: %75,00 → %100,00

Önceki eksikler:

- Hiç çalışmayan satırlar: 39, 49, 72
- Satır 48: 2 daldan 1 tanesi kapsanmamış
- Satır 71: 2 daldan 1 tanesi kapsanmamış

Denemeler:

1. geçti

### com.casfms.service.AircraftService

- Sonuç: **eklendi**
- Test dosyası: `backend/src/test/java/com/casfms/aigen/service/AircraftServiceAiGenTest.java` (2 test)
- Satır kapsamı: %92,31 → %100,00; dal kapsamı: %66,67 → %100,00

Önceki eksikler:

- Hiç çalışmayan satırlar: 48, 67
- Satır 47: 2 daldan 1 tanesi kapsanmamış
- Satır 66: 2 daldan 1 tanesi kapsanmamış

Denemeler:

1. geçti

## Gemini'ye gönderilenler

Her istekte ayrıca sabit kural metni ve kapsanmamış satır listesi bulunur. Gizlenen değerler (parola, anahtar ...) `<GİZLENDİ>` olarak gönderilir; burada yalnızca sayıları yazar.

| Hedef | İstek | İçerik | Boyut (bayt) | Gizlenen değer |
|---|---:|---|---:|---:|
| AircraftTypeService | 1 | backend/src/main/java/com/casfms/service/AircraftTypeService.java | 3896 | 0 |
| AircraftTypeService | 1 | backend/src/main/java/com/casfms/domain/AircraftType.java (yalnızca imza) | 384 | 0 |
| AircraftTypeService | 1 | backend/src/main/java/com/casfms/domain/Hardpoint.java (yalnızca imza) | 285 | 0 |
| AircraftTypeService | 1 | backend/src/main/java/com/casfms/dto/AircraftTypeRequest.java (yalnızca imza) | 244 | 0 |
| AircraftTypeService | 1 | backend/src/main/java/com/casfms/dto/AircraftTypeResponse.java (yalnızca imza) | 316 | 0 |
| AircraftTypeService | 1 | backend/src/main/java/com/casfms/exception/ConflictException.java (yalnızca imza) | 148 | 0 |
| AircraftTypeService | 1 | backend/src/main/java/com/casfms/exception/NotFoundException.java (yalnızca imza) | 148 | 0 |
| AircraftTypeService | 1 | backend/src/main/java/com/casfms/repository/AircraftRepository.java (yalnızca imza) | 386 | 0 |
| AircraftTypeService | 1 | backend/src/main/java/com/casfms/repository/AircraftTypeRepository.java (yalnızca imza) | 229 | 0 |
| AircraftTypeService | 1 | backend/src/main/java/com/casfms/repository/HardpointCompatibilityRepository.java (yalnızca imza) | 494 | 0 |
| AircraftTypeService | 1 | backend/src/main/java/com/casfms/repository/HardpointRepository.java (yalnızca imza) | 432 | 0 |
| AircraftTypeService | 1 | backend/src/main/java/com/casfms/repository/MissionLoadoutRepository.java (yalnızca imza) | 306 | 0 |
| AircraftTypeService | 1 | **İstek toplamı** | 7268 | **0** |
| AircraftService | 1 | backend/src/main/java/com/casfms/service/AircraftService.java | 3182 | 0 |
| AircraftService | 1 | backend/src/main/java/com/casfms/domain/Aircraft.java (yalnızca imza) | 213 | 0 |
| AircraftService | 1 | backend/src/main/java/com/casfms/domain/AircraftType.java (yalnızca imza) | 384 | 0 |
| AircraftService | 1 | backend/src/main/java/com/casfms/domain/Squadron.java (yalnızca imza) | 166 | 0 |
| AircraftService | 1 | backend/src/main/java/com/casfms/dto/AircraftRequest.java (yalnızca imza) | 125 | 0 |
| AircraftService | 1 | backend/src/main/java/com/casfms/dto/AircraftResponse.java (yalnızca imza) | 271 | 0 |
| AircraftService | 1 | backend/src/main/java/com/casfms/exception/ConflictException.java (yalnızca imza) | 148 | 0 |
| AircraftService | 1 | backend/src/main/java/com/casfms/exception/NotFoundException.java (yalnızca imza) | 148 | 0 |
| AircraftService | 1 | backend/src/main/java/com/casfms/repository/AircraftRepository.java (yalnızca imza) | 386 | 0 |
| AircraftService | 1 | backend/src/main/java/com/casfms/repository/AircraftTypeRepository.java (yalnızca imza) | 229 | 0 |
| AircraftService | 1 | backend/src/main/java/com/casfms/repository/MissionRepository.java (yalnızca imza) | 854 | 0 |
| AircraftService | 1 | backend/src/main/java/com/casfms/repository/SquadronRepository.java (yalnızca imza) | 208 | 0 |
| AircraftService | 1 | **İstek toplamı** | 6314 | **0** |

## Paketlere göre kapsam (önce → sonra)

| Paket | Satır | Dal |
|---|---|---|
| com.casfms.calc | %100,00 → %100,00 | %97,50 → %97,50 |
| com.casfms.service | %98,17 → %98,68 | %94,93 → %96,28 |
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
