package com.casfms.e2e;

import java.util.concurrent.atomic.AtomicLong;

/** Testlerin oluşturduğu kayıtlar için benzersiz değerler (zaman damgası); aynı ortamda tekrar koşulabilir. */
final class TestData {

    private static final AtomicLong LAST_STAMP = new AtomicLong();

    private TestData() {
    }

    /** Ör. "E2E Yük 1798300000000". */
    static String uniqueName(String prefix) {
        return prefix + " " + nextStamp();
    }

    /** 10 haneli sicil no: 7 + zaman damgasının son 9 hanesi. Seed sicil numaraları 6 haneli olduğu için çakışmaz. */
    static String uniqueServiceNumber() {
        return "7%09d".formatted(nextStamp() % 1_000_000_000L);
    }

    /** Aynı milisaniyede iki kez çağrılsa da farklı değer verir. */
    private static long nextStamp() {
        return LAST_STAMP.updateAndGet(last -> Math.max(last + 1, System.currentTimeMillis()));
    }
}
