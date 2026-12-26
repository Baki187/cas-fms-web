package com.casfms.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.casfms.agent.Coverage.BranchGap;
import com.casfms.agent.Coverage.ClassCoverage;
import com.casfms.agent.Coverage.Counts;

class JacocoXmlParserTest {

    // 10: tam, 11: iki daldan biri eksik, 12: hiç çalışmamış, 13: hiç çalışmamış ve dört dalın dördü de eksik
    private static final String XML = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <!DOCTYPE report PUBLIC "-//JACOCO//DTD Report 1.1//EN" "report.dtd">
        <report name="ornek">
          <package name="com/casfms/service">
            <class name="com/casfms/service/A" sourcefilename="A.java">
              <method name="x" desc="()V" line="10"><counter type="LINE" missed="99" covered="99"/></method>
              <counter type="LINE" missed="2" covered="2"/>
            </class>
            <sourcefile name="A.java">
              <line nr="10" mi="0" ci="3" mb="0" cb="0"/>
              <line nr="11" mi="0" ci="4" mb="1" cb="1"/>
              <line nr="12" mi="2" ci="0" mb="0" cb="0"/>
              <line nr="13" mi="5" ci="0" mb="4" cb="0"/>
              <counter type="INSTRUCTION" missed="7" covered="7"/>
              <counter type="BRANCH" missed="5" covered="1"/>
              <counter type="LINE" missed="2" covered="2"/>
            </sourcefile>
            <counter type="BRANCH" missed="5" covered="1"/>
            <counter type="LINE" missed="2" covered="2"/>
          </package>
          <counter type="BRANCH" missed="5" covered="15"/>
          <counter type="LINE" missed="2" covered="8"/>
        </report>
        """;

    private static Coverage parse() throws IOException {
        return JacocoXmlParser.parse(new ByteArrayInputStream(XML.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    @DisplayName("Kapsanmamış satırlar ve kısmen kapsanmış dallar satır numarasıyla bulunur")
    void findsUncoveredLinesAndBranches() throws IOException {
        ClassCoverage a = parse().classes().get("com.casfms.service.A");

        assertEquals(List.of(12, 13), a.uncoveredLines());
        assertEquals(List.of(new BranchGap(11, 1, 2), new BranchGap(13, 4, 4)), a.branchGaps());
        assertEquals(new Counts(2, 2, 5, 1), a.counts());
    }

    @Test
    @DisplayName("Paket ve genel toplam yalnızca kendi sayaçlarından okunur")
    void readsPackageAndTotalCounters() throws IOException {
        Coverage coverage = parse();

        assertEquals(new Counts(2, 2, 5, 1), coverage.packages().get("com.casfms.service"));
        assertEquals(new Counts(2, 8, 5, 15), coverage.total());
        assertEquals(80.0, coverage.total().linePercent());
        assertEquals(75.0, coverage.total().branchPercent());
    }

    @Test
    @DisplayName("Ölçülecek dal yoksa kapsam %100 sayılır")
    void noBranchesMeansFullCoverage() {
        assertTrue(new Counts(0, 3, 0, 0).branchPercent() == 100);
    }
}
