package com.casfms.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CodeExtractorTest {

    private static Optional<String> extract(String reply) {
        return CodeExtractor.extract(reply, "XAiGenTest");
    }

    @Test
    @DisplayName("Tek blok: çevresindeki açıklama atılır")
    void singleBlock() {
        assertEquals(Optional.of("class XAiGenTest {\n}\n"),
            extract("İşte test:\n```java\nclass XAiGenTest {\n}\n```\nKolay gelsin."));
    }

    @Test
    @DisplayName("Windows satır sonları ve dil etiketi olmayan blok da okunur")
    void windowsLineEndings() {
        assertEquals(Optional.of("class XAiGenTest {}\n"), extract("```\r\nclass XAiGenTest {}\r\n```\r\n"));
    }

    @Test
    @DisplayName("Birden çok blok: beklenen sınıfı tanımlayan tek blok alınır")
    void multipleBlocksWithOneCandidate() {
        assertEquals(Optional.of("class XAiGenTest {}\n"),
            extract("```java\nint a = 1;\n```\n```java\nclass XAiGenTest {}\n```\n"));
    }

    @Test
    @DisplayName("Birden çok blok aynı sınıfı tanımlıyorsa hiçbiri alınmaz")
    void ambiguousBlocks() {
        assertEquals(Optional.empty(),
            extract("```java\nclass XAiGenTest {}\n```\n```java\nclass XAiGenTest { }\n```\n"));
    }

    @Test
    @DisplayName("Blok yok veya kapanmamış: boş")
    void noBlock() {
        assertEquals(Optional.empty(), extract("class XAiGenTest {}"));
        assertEquals(Optional.empty(), extract("```java\nclass XAiGenTest {"));
        assertEquals(Optional.empty(), extract(""));
    }
}
