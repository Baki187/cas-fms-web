package com.casfms.agent;

import static com.casfms.agent.Fixtures.coverage;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.casfms.agent.Coverage.ClassCoverage;
import com.casfms.agent.Coverage.Counts;
import com.casfms.agent.TargetSelector.Selection;

class TargetSelectorTest {

    private static Selection select(int max, List<String> blocked, ClassCoverage... classes) {
        Map<String, ClassCoverage> map = new LinkedHashMap<>();
        for (ClassCoverage c : classes) {
            map.put(c.fullName(), c);
        }
        return TargetSelector.select(new Coverage(new Counts(0, 0, 0, 0), Map.of(), map), max,
            c -> blocked.contains(c.simpleName()) ? Optional.of("engel") : Optional.empty());
    }

    private static List<String> names(Selection selection) {
        return selection.targets().stream().map(ClassCoverage::simpleName).toList();
    }

    @Test
    @DisplayName("Önce kaçırılan dal, sonra kaçırılan satır sayısına göre sıralanır; ilk N alınır")
    void ordersByMissedBranchesThenLines() {
        Selection selection = select(3, List.of(),
            coverage("com.casfms.service", "Az", 9, 1),
            coverage("com.casfms.service", "OrtaAzSatir", 1, 4),
            coverage("com.casfms.service", "Cok", 0, 6),
            coverage("com.casfms.service", "OrtaCokSatir", 2, 4));

        assertEquals(List.of("Cok", "OrtaCokSatir", "OrtaAzSatir"), names(selection));
    }

    @Test
    @DisplayName("DTO, config, CasFmsApplication ve aigen hedef olamaz")
    void excludesConfiguredPackages() {
        Selection selection = select(10, List.of(),
            coverage("com.casfms.dto", "UserRequest", 9, 9),
            coverage("com.casfms.config", "SecurityConfig", 9, 9),
            coverage("com.casfms", "CasFmsApplication", 9, 9),
            coverage("com.casfms.aigen.service", "Uretilen", 9, 9),
            coverage("com.casfms.service", "Gercek", 1, 1));

        assertEquals(List.of("Gercek"), names(selection));
    }

    @Test
    @DisplayName("Tam kapsanmış sınıf seçilmez")
    void ignoresFullyCoveredClasses() {
        assertEquals(List.of(), names(select(3, List.of(), coverage("com.casfms.service", "Tam", 0, 0))));
    }

    @Test
    @DisplayName("Engeli olan sınıf nedeniyle atlanır, yerine sıradaki alınır")
    void skipsObstructedClass() {
        Selection selection = select(1, List.of("Kapali"),
            coverage("com.casfms.service", "Kapali", 0, 5), coverage("com.casfms.service", "Acik", 0, 2));

        assertEquals(List.of("Acik"), names(selection));
        assertEquals("com.casfms.service.Kapali", selection.skipped().getFirst().className());
    }
}
