package com.casfms.weather;

import java.net.URI;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Hava durumu servisine HTTP ile bağlanan istemci (REQ-WX-01). Servis prototipte uygulamanın kendi
 * /api/mock-weather ucudur, ama istemci onu dış bir servis gibi kullanır: yalnızca adres ve zaman aşımı bilir.
 *
 * Her türlü hata (bağlantı, zaman aşımı, 4xx/5xx, okunamayan veya geçersiz cevap)
 * {@link WeatherUnavailableException} olur; çağıran standart atmosfere döner (REQ-WX-03).
 */
@Component
public class HttpWeatherClient implements WeatherClient {

    private final String baseUrl;
    private final RestClient restClient;

    public HttpWeatherClient(@Value("${weather.base-url}") String baseUrl,
                             @Value("${weather.timeout-ms}") int timeoutMs) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeoutMs);
        requestFactory.setReadTimeout(timeoutMs);
        this.baseUrl = baseUrl;
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    @Override
    public WeatherData fetch(double lat, double lon) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl)
            .queryParam("lat", lat)
            .queryParam("lon", lon)
            .build().toUri();
        RawWeather raw;
        try {
            raw = restClient.get().uri(uri).retrieve().body(RawWeather.class);
        } catch (RuntimeException ex) { // RestClientException: bağlantı, zaman aşımı, 4xx/5xx, bozuk JSON
            throw new WeatherUnavailableException("Hava durumu servisine ulaşılamadı", ex);
        }
        return validate(raw);
    }

    /** Servisin ham cevabı; alanlar eksik olabileceği için sarmalayıcı tipler. */
    record RawWeather(Double windSpeedKt, Double windDirectionDeg, Double temperatureC, Double pressureHpa) {
    }

    /** Cevabı doğrular: alan eksik/null, negatif rüzgâr veya 0–359 dışı yön geçersizdir. */
    static WeatherData validate(RawWeather raw) {
        if (raw == null || raw.windSpeedKt() == null || raw.windDirectionDeg() == null
                || raw.temperatureC() == null || raw.pressureHpa() == null) {
            throw new WeatherUnavailableException("Hava durumu cevabında eksik alan var");
        }
        if (!(raw.windSpeedKt() >= 0)) { // NaN da reddedilir
            throw new WeatherUnavailableException("Hava durumu cevabında rüzgâr hızı negatif");
        }
        if (!(raw.windDirectionDeg() >= 0 && raw.windDirectionDeg() < 360)) {
            throw new WeatherUnavailableException("Hava durumu cevabında rüzgâr yönü 0–359 dışında");
        }
        return new WeatherData(raw.windSpeedKt(), raw.windDirectionDeg(), raw.temperatureC(), raw.pressureHpa());
    }
}
