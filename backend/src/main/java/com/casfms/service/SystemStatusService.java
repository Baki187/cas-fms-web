package com.casfms.service;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.casfms.domain.AirBase;
import com.casfms.dto.SystemStatusResponse;
import com.casfms.dto.SystemStatusResponse.BaseWeather;
import com.casfms.dto.SystemStatusResponse.ServiceStatus;
import com.casfms.repository.AirBaseRepository;
import com.casfms.weather.WeatherClient;
import com.casfms.weather.WeatherData;

import lombok.RequiredArgsConstructor;

/**
 * Sistem durumu: hava durumu servisi ve bakım modu. Hava durumu servisi kapalıyken de yanıt verir (REQ-WX-03).
 *
 * Sınıf bilerek @Transactional değildir: hava durumu cevabı beklenirken veritabanı bağlantısı tutulmaz.
 */
@Service
@RequiredArgsConstructor
public class SystemStatusService {

    private static final Logger log = LoggerFactory.getLogger(SystemStatusService.class);

    private final AirBaseRepository airBaseRepository;
    private final WeatherClient weatherClient;
    private final SystemSettingCache settings;

    public SystemStatusResponse status() {
        // Varsayılan üs: ilk kayıt (başlangıç verisinde LTAT). Hiç üs yoksa hava durumu sorulamaz.
        BaseWeather weather = airBaseRepository.findFirstByOrderByIdAsc()
            .flatMap(this::fetchWeather)
            .orElse(null);
        return new SystemStatusResponse(ServiceStatus.UP,
            weather == null ? ServiceStatus.DOWN : ServiceStatus.UP,
            settings.isMaintenanceMode(), weather);
    }

    private Optional<BaseWeather> fetchWeather(AirBase base) {
        try {
            WeatherData data = weatherClient.fetch(base.getLatitude(), base.getLongitude());
            return Optional.ofNullable(data).map(d -> BaseWeather.from(base, d));
        } catch (RuntimeException ex) { // CalculationService ile aynı: hangi hata olursa olsun sistem çökmez
            log.warn("Sistem durumu: hava durumu alınamadı: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
