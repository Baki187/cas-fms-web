# AI Agent raporu

| | |
|---|---|
| Tarih | 2026-12-27 12:32 |
| Model | gemini-3.5-flash-lite |
| Hedef sayısı | 2 |
| Eklenen test | 3 (2 sınıf) |
| Ayrılan test metodu | 0 |
| Genel satır kapsamı | %98,56 → %98,69 |
| Genel dal kapsamı | %94,51 → %94,94 |
| `mvnw verify` | geçti |
| Testsiz gereksinim | 0 |

## Özet

| Hedef | Sonuç | Deneme | Eklenen metot | Ayrılan metot | Satır | Dal |
|---|---|---:|---:|---:|---|---|
| `MissionDashboardService` | eklendi | 1 | 2 | 0 | %100,00 → %100,00 | %66,67 → %100,00 |
| `SessionService` | eklendi | 1 | 1 | 0 | %92,00 → %100,00 | %87,50 → %87,50 |

## Hedefler

### com.casfms.service.MissionDashboardService

- Sonuç: **eklendi**
- Test dosyası: `backend/src/test/java/com/casfms/aigen/service/MissionDashboardServiceAiGenTest.java` (2 test)
- Satır kapsamı: %100,00 → %100,00; dal kapsamı: %66,67 → %100,00
- **Dikkat: Olası totoloji: pilotDashboardWhenApprovedMissionHasFuelCalculation. Beklenen değerlerin hepsi taklidin (mock) döndürdüğü değerden geliyor; test gerçek davranışı doğrulamıyor olabilir.**

Önceki eksikler:

- Satır 84: 2 daldan 1 tanesi kapsanmamış
- Satır 85: 2 daldan 1 tanesi kapsanmamış

Denemeler:

1. geçti

### com.casfms.service.SessionService

- Sonuç: **eklendi**
- Test dosyası: `backend/src/test/java/com/casfms/aigen/service/SessionServiceAiGenTest.java` (1 test)
- Satır kapsamı: %92,00 → %100,00; dal kapsamı: %87,50 → %87,50
- **Dikkat: dal kapsamı artmadı**

Önceki eksikler:

- Hiç çalışmayan satırlar: 70, 71
- Satır 66: 2 daldan 1 tanesi kapsanmamış

Denemeler:

1. geçti

## Gemini'ye gönderilenler

Her istekte ayrıca sabit kural metni ve kapsanmamış satır listesi bulunur. Gizlenen değerler (parola, anahtar ...) `<GİZLENDİ>` olarak gönderilir; burada yalnızca sayıları yazar.

| Hedef | İstek | İçerik | Boyut (bayt) | Gizlenen değer |
|---|---:|---|---:|---:|
| MissionDashboardService | 1 | backend/src/main/java/com/casfms/service/MissionDashboardService.java | 4059 | 0 |
| MissionDashboardService | 1 | backend/src/main/java/com/casfms/domain/FuelCalculation.java (yalnızca imza) | 701 | 0 |
| MissionDashboardService | 1 | backend/src/main/java/com/casfms/domain/Mission.java (yalnızca imza) | 751 | 0 |
| MissionDashboardService | 1 | backend/src/main/java/com/casfms/domain/MissionReview.java (yalnızca imza) | 274 | 0 |
| MissionDashboardService | 1 | backend/src/main/java/com/casfms/domain/MissionStatus.java (yalnızca imza) | 122 | 0 |
| MissionDashboardService | 1 | backend/src/main/java/com/casfms/domain/ReviewDecision.java (yalnızca imza) | 90 | 0 |
| MissionDashboardService | 1 | backend/src/main/java/com/casfms/dto/MissionSummaryResponse.java (yalnızca imza) | 298 | 0 |
| MissionDashboardService | 1 | backend/src/main/java/com/casfms/dto/PilotDashboardResponse.java (yalnızca imza) | 301 | 0 |
| MissionDashboardService | 1 | backend/src/main/java/com/casfms/dto/PlannerDashboardResponse.java (yalnızca imza) | 486 | 0 |
| MissionDashboardService | 1 | backend/src/main/java/com/casfms/repository/FuelCalculationRepository.java (yalnızca imza) | 589 | 0 |
| MissionDashboardService | 1 | backend/src/main/java/com/casfms/repository/MissionRepository.java (yalnızca imza) | 854 | 0 |
| MissionDashboardService | 1 | backend/src/main/java/com/casfms/repository/MissionReviewRepository.java (yalnızca imza) | 491 | 0 |
| MissionDashboardService | 1 | backend/src/test/java/com/casfms/service/MissionDashboardServiceTest.java | 3644 | 0 |
| MissionDashboardService | 1 | **İstek toplamı** | 12660 | **0** |
| SessionService | 1 | backend/src/main/java/com/casfms/service/SessionService.java | 3125 | 0 |
| SessionService | 1 | backend/src/main/java/com/casfms/domain/Role.java (yalnızca imza) | 87 | 0 |
| SessionService | 1 | backend/src/main/java/com/casfms/domain/User.java (yalnızca imza) | 276 | 0 |
| SessionService | 1 | backend/src/main/java/com/casfms/repository/UserRepository.java (yalnızca imza) | 547 | 0 |
| SessionService | 1 | **İstek toplamı** | 4035 | **0** |

## Paketlere göre kapsam (önce → sonra)

| Paket | Satır | Dal |
|---|---|---|
| com.casfms.calc | %100,00 → %100,00 | %97,50 → %97,50 |
| com.casfms.service | %98,68 → %98,88 | %96,28 → %96,96 |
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
