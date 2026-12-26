package com.casfms.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.casfms.domain.WaypointType;
import com.casfms.dto.CalculationResponse;
import com.casfms.dto.MissionDetailResponse;
import com.casfms.dto.MissionDetailResponse.AircraftRef;
import com.casfms.dto.MissionDetailResponse.LoadoutItem;
import com.casfms.dto.MissionDetailResponse.PilotRef;
import com.casfms.dto.MissionDetailResponse.ThreatSiteItem;
import com.casfms.dto.MissionDetailResponse.WaypointItem;
import com.casfms.dto.RouteLegView;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;

/**
 * Uçuş kartı PDF içeriği (REQ-KNEE-01). Yakıt değerleri burada hesaplanmaz: örnek DTO'daki sayıların PDF'e
 * istenen biçimde (tam sayıya yuvarlanmış lb, 4 ondalık koordinat, 1 ondalık NM) yazıldığı denetlenir.
 */
@Tag("REQ-KNEE-01")
class KneeboardPdfGeneratorTest {

    private final KneeboardPdfGenerator generator = new KneeboardPdfGenerator();

    private static MissionDetailResponse mission(List<ThreatSiteItem> threats) {
        return mission("Şafak Görevi", new AircraftRef(1L, "91-0011", 1L, "F-16C Blok 50"),
            new PilotRef(2L, "Yzb.", "Pilot Bir"), threats);
    }

    private static MissionDetailResponse mission(String name, AircraftRef aircraft, PilotRef pilot,
                                                 List<ThreatSiteItem> threats) {
        LocalDateTime t = LocalDateTime.of(2026, 12, 1, 10, 0);
        return new MissionDetailResponse(7L, name, null, 15, "Planlamacı Bir", aircraft, pilot,
            List.of(new LoadoutItem(3L, 3, 1000, 4L, "Mk-82", 500, 6)),
            List.of(new WaypointItem(1, WaypointType.BASE, 38.4353, 38.0909),
                    new WaypointItem(2, WaypointType.IP, 38.2, 38.8),
                    new WaypointItem(3, WaypointType.TARGET, 38.0, 39.5)),
            threats, t, t);
    }

    private static CalculationResponse calculation(boolean fallbackUsed) {
        RouteLegView.Point a = new RouteLegView.Point(38.4353, 38.0909);
        RouteLegView.Point b = new RouteLegView.Point(38.2, 38.8);
        RouteLegView.Point c = new RouteLegView.Point(38.0, 39.5);
        return new CalculationResponse(9L, LocalDateTime.of(2026, 12, 1, 10, 5),
            12, 26450.4, 3360, 430.0, 70.4,
            1640.4, 840.0, 2480.6, 2111.5, 3111.2,
            true, List.of(), new CalculationResponse.Coded("NONE", ""),
            List.of(new RouteLegView(a, b, 36.04, List.of(a, b)), new RouteLegView(b, c, 34.36, List.of(b, c))),
            new CalculationResponse.Weather(20, 90, 15, 1013.25, LocalDateTime.of(2026, 12, 1, 10, 5)),
            fallbackUsed, List.of());
    }

    private static String text(byte[] pdf) throws IOException {
        PdfReader reader = new PdfReader(pdf);
        try {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            StringBuilder sb = new StringBuilder();
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                sb.append(extractor.getTextFromPage(page)).append('\n');
            }
            return sb.toString();
        } finally {
            reader.close();
        }
    }

    @Test
    @DisplayName("REQ-KNEE-01: PDF '%PDF' ile başlar; görev adı, BINGO ve Türkçe karakterli ifadeler doğru okunur")
    void pdfContainsMissionNameBingoAndTurkishText() throws IOException {
        byte[] pdf = generator.generate(mission(List.of()), calculation(false), LocalDateTime.of(2026, 12, 2, 9, 30));

        assertThat(new String(pdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        assertThat(text(pdf)).contains("Şafak Görevi", "BINGO", "Görev Noktası", "Giriş Noktası", "Üs",
            "CAS-FMS UÇUŞ KARTI", "YAKIT ÖZETİ", "Kısıtlı bölge yok");
    }

    @Test
    @DisplayName("REQ-KNEE-01: Başlık, rota, yükleme, yakıt (tam sayı), kısıtlı bölge ve hava durumu içerikleri")
    void pdfContainsAllSections() throws IOException {
        ThreatSiteItem sa6 = new ThreatSiteItem(5L, 6L, "SA-6", 13.0, 38.1, 39.1);
        String text = text(generator.generate(mission(List.of(sa6)), calculation(true),
            LocalDateTime.of(2026, 12, 2, 9, 30)));

        assertThat(text)
            // başlık
            .contains("91-0011", "F-16C Blok 50", "Yzb. Pilot Bir", "02.12.2026 09:30")
            // rota: 4 ondalık koordinat, 1 ondalık bacak mesafesi (36.04 → 36.0, 34.36 → 34.4)
            .contains("38.4353", "38.0909", "39.5000", "36.0", "34.4")
            // yükleme
            .contains("Mk-82", "500", "6.0")
            // yakıt: tam sayıya yuvarlanmış (26450.4 → 26450, 1640.4 → 1640, 2480.6 → 2481, 2111.5 → 2112, 3111.2 → 3111)
            .contains("26450", "1640", "840", "2481", "2112", "3111", "JOKER")
            // kısıtlı bölge: tip, merkez, yarıçap
            .contains("SA-6", "38.1000, 39.1000", "13.0")
            // hava durumu ve standart atmosfer notu
            .contains("20 kt", "90°", "15 °C", "1013.3 hPa", "Standart atmosfer kullanıldı");
    }

    @Test
    @DisplayName("REQ-KNEE-01: Hava durumu servisten geldiyse standart atmosfer notu yazılmaz")
    void noFallbackNote() throws IOException {
        String text = text(generator.generate(mission(List.of()), calculation(false), null));
        assertThat(text).doesNotContain("Standart atmosfer kullanıldı");
    }

    @Test
    @DisplayName("REQ-KNEE-01: Uçak kaydında kuyruk no ve tip adı boşsa kartta 'null' değil '—' yazar")
    void emptyAircraftFieldsArePrintedAsDash() throws IOException {
        MissionDetailResponse mission = mission("Şafak Görevi", new AircraftRef(1L, null, 1L, null),
            new PilotRef(2L, "Yzb.", "Pilot Bir"), List.of());

        String text = text(generator.generate(mission, calculation(false), LocalDateTime.of(2026, 12, 2, 9, 30)));

        // kuyruk no "—", ayırıcı " — ", tip adı "—"
        assertThat(text).doesNotContain("null").contains("— — —");
    }

    @Test
    @DisplayName("REQ-KNEE-01: Pilotun rütbesi ve adı ile görev adı boşsa kartta ve PDF başlığında 'null' yazmaz")
    void emptyPilotAndMissionNameArePrintedAsDash() throws IOException {
        MissionDetailResponse mission = mission(null, new AircraftRef(1L, "91-0011", 1L, "F-16C Blok 50"),
            new PilotRef(2L, null, null), List.of());

        byte[] pdf = generator.generate(mission, calculation(false), LocalDateTime.of(2026, 12, 2, 9, 30));

        assertThat(text(pdf)).doesNotContain("null").contains("— —");
        PdfReader reader = new PdfReader(pdf);
        assertThat(reader.getInfo().get("Title")).isEqualTo("CAS-FMS Uçuş Kartı — —");
        reader.close();
    }
}
