package com.casfms.agent;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Gemini'ye gidecek metindeki gizli değerleri {@link #PLACEHOLDER} ile değiştirir. Şüphede kalınca gizler:
 * adı parola/anahtar çağrıştıran bir sabitin değeri zararsız olsa da gizlenir. Satır numaraları korunur.
 */
public final class SecretRedactor {

    public static final String PLACEHOLDER = "<GİZLENDİ>";

    private static final String LITERAL = "\"\"\"(?:[^\"\\\\]|\\\\.|\"(?!\"\"))*+\"\"\"|\"(?:[^\"\\\\\\r\\n]|\\\\.)*+\"";

    /** password, passwordHash, API_KEY, jwtSecret, key, settingKey ... ("keyboard", "monkey" değil) */
    private static final String SECRET_NAME = "\\b(?:\\w*(?i:password|passwd|pwd|parola|sifre|şifre|secret|token|apikey)\\w*"
        + "|(?:\\w*_)?(?:KEYS?|keys?)(?:_\\w*)?|\\w*[a-z0-9]Keys?(?:[A-Z_]\\w*)?|key[A-Z]\\w*)";

    /** ad = ... "değer" ...;  — ifadenin sonuna kadar tüm metinler; "==" karşılaştırması hariç */
    private static final Pattern ASSIGNMENT = Pattern.compile(
        SECRET_NAME + "(?:\\[])?\\s*=(?!=)(?:[^;\"]|" + LITERAL + ")*+", Pattern.DOTALL);

    /** setPassword("değer") */
    private static final Pattern SETTER = Pattern.compile(
        "\\bset\\w*(?:(?i:password|passwd|parola|sifre|şifre|secret|token)|Key)\\w*\\s*\\(\\s*(?:" + LITERAL + ")",
        Pattern.DOTALL);

    private static final Pattern STRING = Pattern.compile(LITERAL, Pattern.DOTALL);

    /** Nerede geçerse geçsin gizlenen değerler: testlerdeki demo parolalar ve Google API anahtarı biçimi. */
    private static final Pattern KNOWN = Pattern.compile(
        "(?i:Test1234!?|Yanlis123!?|YeniParola\\d+)|AIza[0-9A-Za-z_-]*");

    private SecretRedactor() {
    }

    /** @param count gizlenen değer sayısı; değerlerin kendisi hiçbir yerde tutulmaz */
    public record Redacted(String text, int count) {
    }

    public static Redacted redact(String text) {
        int[] count = {0};
        String result = hideStrings(text, ASSIGNMENT, count);
        result = hideStrings(result, SETTER, count);
        result = KNOWN.matcher(result).replaceAll(match -> {
            count[0]++;
            return Matcher.quoteReplacement(PLACEHOLDER);
        });
        return new Redacted(result, count[0]);
    }

    private static String hideStrings(String text, Pattern statement, int[] count) {
        return statement.matcher(text).replaceAll(found -> Matcher.quoteReplacement(
            STRING.matcher(found.group()).replaceAll(string -> {
                String literal = string.group();
                if (literal.equals("\"\"") || literal.contains(PLACEHOLDER)) {
                    return Matcher.quoteReplacement(literal);
                }
                count[0]++;
                String lineBreaks = "\n".repeat((int) literal.chars().filter(c -> c == '\n').count());
                return Matcher.quoteReplacement('"' + PLACEHOLDER + '"' + lineBreaks);
            })));
    }
}
