package com.casfms.agent;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** LLM yanıtındaki ``` kod bloklarından test sınıfını çıkarır. */
public final class CodeExtractor {

    private static final Pattern BLOCK = Pattern.compile(
        "^[ \\t]*```(?:java)?[ \\t]*\\R(.*?)^[ \\t]*```[ \\t]*$", Pattern.DOTALL | Pattern.MULTILINE | Pattern.CASE_INSENSITIVE);

    private CodeExtractor() {
    }

    /**
     * Beklenen sınıfı tanımlayan tek blok döner. Blok yoksa veya birden çok blok aynı sınıfı tanımlıyorsa boş döner:
     * hangisinin geçerli olduğu tahmin edilmez.
     */
    public static Optional<String> extract(String reply, String className) {
        Pattern declaration = Pattern.compile("\\bclass\\s+" + Pattern.quote(className) + "\\b");
        List<String> blocks = BLOCK.matcher(reply).results().map(match -> match.group(1))
            .filter(code -> declaration.matcher(code).find()).toList();
        return blocks.size() == 1 ? Optional.of(blocks.get(0).strip() + "\n") : Optional.empty();
    }
}
