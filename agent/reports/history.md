# AI Agent çalıştırma kaydı

Her çalıştırma sona bir satır ekler; eski satırlar değiştirilmez.

| Tarih | Model | Hedef | Eklenen test | Satır kapsamı | Dal kapsamı |
|---|---|---:|---:|---|---|
| 2026-12-26 18:29 | gemini-3.8-flash | 1 | 0 (0 sınıf) | %97,24 → %97,24 | %90,51 → %90,51 |
| 2026-12-26 18:58 | gemini-3.5-flash-lite | 1 | 4 (1 sınıf) | %97,24 → %97,63 | %90,51 → %90,51 |
| 2026-12-26 19:10 | insan incelemesi | 1 | -4 (1 sınıf reddedildi: GlobalExceptionHandlerAiGenTest) | %97,63 → %97,24 | %90,51 → %90,51 |
| 2026-12-26 19:22 | gemini-3.5-flash-lite | 1 | 0 (0 sınıf) | %97,24 → %97,24 | %90,51 → %90,51 |
| 2026-12-26 19:39 | gemini-3.5-flash-lite | 1 | 15 (1 sınıf) | %97,24 → %97,76 | %90,51 → %90,93 |
| 2026-12-26 19:43 | gemini-3.5-flash-lite | 3 | 7 (2 sınıf) | %97,76 → %97,83 | %90,93 → %92,41 |
| 2026-12-26 19:54 | insan incelemesi | 3 | 0 (2 sınıf kabul: KneeboardPdfGenerator elle güçlendirildi, UserAdminService; HttpWeatherClient güvenlik reddi onaylandı) | %97,83 → %97,83 | %92,41 → %92,41 |
| 2026-12-27 09:11 | gemini-3.5-flash-lite | 2 | 7 (2 sınıf) | %97,83 → %98,23 | %92,62 → %93,46 |
| 2026-12-27 | insan incelemesi (PR #1) | 2 | 0 (2 sınıf: RoutePlanner kabul; RoutePathJson kısmen kabul, 2 totoloji testi elle gidiş-dönüş testine çevrildi) | %98,23 → %98,23 | %93,46 → %93,46 |
| 2026-12-27 | insan incelemesi (totoloji uyarısı) | 1 | 0 (UserAdminService: 2026-12-26'da incelenmeden kabul edilen 1 test elle güçlendirildi) | %98,23 → %98,23 | %93,46 → %93,46 |
| 2026-12-27 | insan incelemesi (koşul silme denemesi) | 1 | 0 (UserAdminService: korumasız koşul için UserAdminServiceTest'e elle 2 test yazıldı) | %98,23 → %98,23 | %93,46 → %93,67 |
| 2026-12-27 11:12 | gemini-3.5-flash-lite | 2 | 5 (2 sınıf) | %98,23 → %98,56 | %93,67 → %94,51 |
| 2026-12-27 12:32 | gemini-3.5-flash-lite | 2 | 3 (2 sınıf) | %98,56 → %98,69 | %94,51 → %94,94 |
| 2026-12-27 | insan incelemesi (PR #3) | 2 | 0 (2 sınıf: MissionDashboardService kabul; SessionService zayıf, elle güçlendirildi ve SessionServiceTest'e elle 2 test yazıldı) | %98,69 → %98,69 | %94,94 → %95,15 |
| 2026-12-30 15:33 | gemini-3.5-flash-lite | 2 | 2 (2 sınıf) | %98,69 → %98,82 | %95,15 → %95,57 |
