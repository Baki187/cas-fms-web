package com.casfms.aigen.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.casfms.domain.WaypointType;
import com.casfms.dto.CalculationResponse;
import com.casfms.dto.MissionDetailResponse;
import com.casfms.dto.RouteLegView;
import com.casfms.service.KneeboardPdfGenerator;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;

@Tag("AI-AGENT")
class KneeboardPdfGeneratorAiGenTest {

    private final KneeboardPdfGenerator generator = new KneeboardPdfGenerator();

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
    @DisplayName("Uçak, pilot ve onay zamanı null olduğunda varsayılan tire (—) değerleri PDF'e basılır")
    void pdfHandlesNullAircraftPilotAndApprovalDate() throws IOException {
        LocalDateTime t = LocalDateTime.of(2026, 12, 1, 10, 0);
        MissionDetailResponse mission = new MissionDetailResponse(
            1L, "Boş Görev", null, 15, "Planlamacı",
            null, null,
            List.of(), List.of(), List.of(), t, t
        );
        CalculationResponse calc = new CalculationResponse(
            1L, t, 10.0, 20000.0, 3000.0, 400.0, 50.0,
            1000.0, 500.0, 1500.0, 1200.0, 2200.0,
            true, List.of(), null, List.of(),
            new CalculationResponse.Weather(10, 180, 20, 1013.0, t),
            false, List.of()
        );

        byte[] pdf = generator.generate(mission, calc, null);
        String extracted = text(pdf);

        assertThat(extracted).contains("Görev", "Boş Görev", "Uçak", "—", "Pilot", "Onay zamanı");
        assertThat(extracted).doesNotContain("null");
    }

    @Test
    @DisplayName("Rota bacak sayısı eşleşmediğinde veya ilk noktada bacak hesabı güvenle atlanır")
    void pdfHandlesMismatchedRouteLegs() throws IOException {
        LocalDateTime t = LocalDateTime.of(2026, 12, 1, 10, 0);
        MissionDetailResponse mission = new MissionDetailResponse(
            1L, "Rota Görevi", null, 15, "Planlamacı",
            null, null,
            List.of(),
            List.of(
                new MissionDetailResponse.WaypointItem(1, WaypointType.BASE, 38.0, 38.0),
                new MissionDetailResponse.WaypointItem(2, WaypointType.TARGET, 39.0, 39.0)
            ),
            List.of(), t, t
        );
        CalculationResponse calc = new CalculationResponse(
            1L, t, 10.0, 20000.0, 3000.0, 400.0, 50.0,
            1000.0, 500.0, 1500.0, 1200.0, 2200.0,
            true, List.of(), null, List.of(),
            new CalculationResponse.Weather(10, 180, 20, 1013.0, t),
            false, List.of()
        );

        byte[] pdf = generator.generate(mission, calc, t);
        String extracted = text(pdf);

        assertThat(extracted).contains("Rota Görevi", "Üs", "Görev Noktası", "—");
        assertThat(extracted).doesNotContain("null");
    }

    @Test
    @DisplayName("Decimal ve hücre yardımcıları null değerler için varsayılan (—) döner")
    void decimalAndCellHandleNullValues() throws IOException {
        LocalDateTime t = LocalDateTime.of(2026, 12, 1, 10, 0);
        MissionDetailResponse mission = new MissionDetailResponse(
            1L, "Null Değer Görevi", null, 15, "Planlamacı",
            null, null,
            List.of(),
            List.of(),
            List.of(), t, t
        );
        CalculationResponse calc = new CalculationResponse(
            1L, t, 10.0, 20000.0, 3000.0, null, null,
            null, null, null, null, null,
            true, List.of(), null, List.of(),
            new CalculationResponse.Weather(10, 180, 20, 1013.0, t),
            false, List.of()
        );

        byte[] pdf = generator.generate(mission, calc, t);
        String extracted = text(pdf);

        assertThat(extracted).contains("Null Değer Görevi", "Yükleme yok", "Kısıtlı bölge yok", "—");
        assertThat(extracted).doesNotContain("null");
    }
}
