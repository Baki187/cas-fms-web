package com.casfms.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.casfms.domain.WaypointType;
import com.casfms.dto.CalculationResponse;
import com.casfms.dto.MissionDetailResponse;
import com.casfms.dto.RouteLegView;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

/**
 * Uçuş kartı (kneeboard) PDF'ini üretir (REQ-KNEE-01): rota noktaları, yükleme, yakıt değerleri (sefer, rezerv,
 * bingo, joker), kısıtlı bölgeler ve hava durumu. Girdi yalnızca DTO'lardır (veritabanı yok) → birim testiyle
 * doğrudan denenebilir.
 *
 * A4, siyah-beyaz. Yazı tipi: DejaVu Sans (açık lisans, src/main/resources/fonts), Identity-H ile PDF'e gömülür;
 * böylece ç, ğ, ı, İ, ö, ş, ü her PDF okuyucuda doğru görünür. Şifreleme kapsam dışı.
 */
@Component
public class KneeboardPdfGenerator {

    private static final String REGULAR_FONT = "fonts/DejaVuSans.ttf";
    private static final String BOLD_FONT = "fonts/DejaVuSans-Bold.ttf";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final String NONE = "—";

    private final Font title;
    private final Font heading;
    private final Font body;
    private final Font bold;

    public KneeboardPdfGenerator() {
        BaseFont regular = loadFont(REGULAR_FONT);
        BaseFont boldFont = loadFont(BOLD_FONT);
        title = new Font(boldFont, 16);
        heading = new Font(boldFont, 11);
        body = new Font(regular, 9);
        bold = new Font(boldFont, 9);
    }

    /** Font sınıf yolundan okunur (jar içinde de çalışır) ve Identity-H ile gömülür. */
    private static BaseFont loadFont(String path) {
        try (InputStream in = KneeboardPdfGenerator.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("PDF yazı tipi bulunamadı: " + path);
            }
            return BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, in.readAllBytes(), null);
        } catch (IOException | DocumentException ex) {
            throw new IllegalStateException("PDF yazı tipi yüklenemedi: " + path, ex);
        }
    }

    public byte[] generate(MissionDetailResponse mission, CalculationResponse calc, LocalDateTime approvedAt) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        try {
            PdfWriter.getInstance(document, out);
            document.addTitle("CAS-FMS Uçuş Kartı — " + orNone(mission.name()));
            document.open();

            document.add(paragraph("CAS-FMS UÇUŞ KARTI", title, 0, 8));
            document.add(header(mission, approvedAt));

            section(document, "ROTA");
            document.add(route(mission.waypoints(), calc.route()));

            section(document, "YÜKLEME");
            document.add(loadout(mission.loadouts()));

            section(document, "YAKIT ÖZETİ (lb)");
            document.add(fuel(calc));

            section(document, "KISITLI BÖLGELER");
            document.add(threats(mission.threatSites()));

            section(document, "HAVA DURUMU");
            document.add(weather(calc));
        } catch (DocumentException ex) {
            throw new IllegalStateException("Uçuş kartı PDF'i üretilemedi", ex);
        } finally {
            document.close();
        }
        return out.toByteArray();
    }

    /** Arayüz metni: nokta tipinin Türkçesi. */
    static String waypointTypeLabel(WaypointType type) {
        return switch (type) {
            case BASE -> "Üs";
            case IP -> "Giriş Noktası";
            case TARGET -> "Görev Noktası";
        };
    }

    private PdfPTable header(MissionDetailResponse m, LocalDateTime approvedAt) {
        PdfPTable t = keyValueTable();
        row(t, "Görev", m.name());
        row(t, "Uçak", m.aircraft() == null ? NONE
            : orNone(m.aircraft().tailNumber()) + " — " + orNone(m.aircraft().aircraftTypeName()));
        row(t, "Pilot", m.pilot() == null ? NONE
            : orNone(m.pilot().rank()) + " " + orNone(m.pilot().fullName()));
        row(t, "Onay zamanı", approvedAt == null ? NONE : approvedAt.format(DATE_TIME));
        return t;
    }

    /**
     * Satır i, nokta i'dir. Bacak mesafesi o noktaya varan bacağın uzunluğudur (bacak i-1: nokta i-1 → nokta i);
     * ilk noktada bacak yoktur.
     */
    private PdfPTable route(List<MissionDetailResponse.WaypointItem> points, List<RouteLegView> legs) {
        PdfPTable t = table(new float[] {1, 3, 2.5f, 2.5f, 2.5f},
            "Sıra", "Nokta tipi", "Enlem", "Boylam", "Bacak (NM)");
        for (int i = 0; i < points.size(); i++) {
            MissionDetailResponse.WaypointItem w = points.get(i);
            boolean hasLeg = i > 0 && i - 1 < legs.size();
            cells(t, String.valueOf(w.sequenceNo()), waypointTypeLabel(w.type()),
                decimal(w.latitude(), 4), decimal(w.longitude(), 4),
                hasLeg ? decimal(legs.get(i - 1).lengthNm(), 1) : NONE);
        }
        return withEmptyRow(t, points.isEmpty(), "Rota noktası yok");
    }

    private PdfPTable loadout(List<MissionDetailResponse.LoadoutItem> items) {
        PdfPTable t = table(new float[] {1.2f, 4, 2, 1.5f}, "İstasyon", "Yük", "Ağırlık (lb)", "Drag index");
        for (MissionDetailResponse.LoadoutItem l : items) {
            cells(t, String.valueOf(l.stationNo()), l.munitionName(), decimal(l.weightLb(), 0), decimal(l.dragIndex(), 1));
        }
        return withEmptyRow(t, items.isEmpty(), "Yükleme yok");
    }

    /** Yakıt değerleri lb, tam sayıya yuvarlanır; BINGO ve JOKER kalın. */
    private PdfPTable fuel(CalculationResponse c) {
        PdfPTable t = keyValueTable();
        row(t, "Brüt ağırlık", decimal(c.grossWeightLb(), 0));
        row(t, "Toplam drag index", decimal(c.totalDragIndex(), 1));
        row(t, "Sefer", decimal(c.tripFuelLb(), 0));
        row(t, "Rezerv", decimal(c.reserveFuelLb(), 0));
        row(t, "Gerekli", decimal(c.requiredFuelLb(), 0));
        t.addCell(cell("BINGO", bold));
        t.addCell(cell(decimal(c.bingoFuelLb(), 0), bold));
        t.addCell(cell("JOKER", bold));
        t.addCell(cell(decimal(c.jokerFuelLb(), 0), bold));
        return t;
    }

    private PdfPTable threats(List<MissionDetailResponse.ThreatSiteItem> sites) {
        PdfPTable t = table(new float[] {3, 4, 2}, "Tip", "Merkez (enlem, boylam)", "Yarıçap (NM)");
        for (MissionDetailResponse.ThreatSiteItem s : sites) {
            cells(t, s.threatTypeName(), decimal(s.latitude(), 4) + ", " + decimal(s.longitude(), 4),
                decimal(s.engagementRadiusNm(), 1));
        }
        return withEmptyRow(t, sites.isEmpty(), "Kısıtlı bölge yok");
    }

    private PdfPTable weather(CalculationResponse c) {
        PdfPTable t = keyValueTable();
        CalculationResponse.Weather w = c.weather();
        row(t, "Rüzgâr", decimal(w.windSpeedKt(), 0) + " kt");
        row(t, "Yön", decimal(w.windDirectionDeg(), 0) + "°");
        row(t, "Sıcaklık", decimal(w.temperatureC(), 0) + " °C");
        row(t, "Basınç", decimal(w.pressureHpa(), 1) + " hPa");
        if (c.fallbackUsed()) {
            t.addCell(cell("Not", bold));
            t.addCell(cell("Standart atmosfer kullanıldı", bold));
        }
        return t;
    }

    // --- yardımcılar ---

    private static Paragraph paragraph(String text, Font font, float before, float after) {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(before);
        p.setSpacingAfter(after);
        return p;
    }

    private void section(Document document, String text) throws DocumentException {
        document.add(paragraph(text, heading, 12, 4));
    }

    private PdfPTable keyValueTable() {
        PdfPTable t = new PdfPTable(new float[] {2, 5});
        t.setWidthPercentage(100);
        return t;
    }

    private void row(PdfPTable t, String key, String value) {
        t.addCell(cell(key, bold));
        t.addCell(cell(value, body));
    }

    private PdfPTable table(float[] widths, String... headers) {
        PdfPTable t = new PdfPTable(widths);
        t.setWidthPercentage(100);
        t.setHeaderRows(1);
        for (String h : headers) {
            t.addCell(cell(h, bold));
        }
        return t;
    }

    private void cells(PdfPTable t, String... values) {
        for (String v : values) {
            t.addCell(cell(v, body));
        }
    }

    private PdfPTable withEmptyRow(PdfPTable t, boolean empty, String text) {
        if (empty) {
            PdfPCell c = cell(text, body);
            c.setColspan(t.getNumberOfColumns());
            c.setHorizontalAlignment(Element.ALIGN_CENTER);
            t.addCell(c);
        }
        return t;
    }

    /** Boş metin "—" olur. Metin "+" ile birleştirilecekse önce buradan geçmeli; yoksa kartta "null" yazar. */
    private static String orNone(String text) {
        return text == null ? NONE : text;
    }

    private static PdfPCell cell(String text, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(orNone(text), font));
        c.setPadding(4);
        return c;
    }

    /** Yerel ayardan bağımsız (ondalık ayırıcı nokta), yarım yukarı yuvarlanır. Değer yoksa "—". */
    private static String decimal(Double value, int decimals) {
        return value == null ? NONE : String.format(Locale.ROOT, "%." + decimals + "f", value);
    }
}
