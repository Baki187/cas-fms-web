package com.casfms.service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.casfms.domain.SystemSetting;
import com.casfms.repository.SystemSettingRepository;

import lombok.RequiredArgsConstructor;

/**
 * Ayarların bellekteki kopyası: bakım modu her API isteğinde sorulduğu için veritabanı yerine buradan okunur
 * (REQ-SYS-02). Değişiklikte hemen geçersiz kılınır; süre sınırı, veritabanı dışarıdan değiştirilirse diyedir.
 *
 * Sınıf bilerek @Transactional değildir: transaction açmak her istekte bir bağlantı tutardı.
 */
@Component
@RequiredArgsConstructor
public class SystemSettingCache {

    private static final long TTL_NANOS = Duration.ofSeconds(10).toNanos();

    private record Snapshot(Map<String, String> values, long version, long loadedAt) {
    }

    private final SystemSettingRepository repository;
    /** Her geçersiz kılmada artar; okuma sürerken yapılan bir değişiklik eski değerin saklanmasına yol açmaz. */
    private final AtomicLong version = new AtomicLong();
    private volatile Snapshot snapshot;

    public boolean isMaintenanceMode() {
        return Boolean.parseBoolean(values().get(SystemSetting.MAINTENANCE_MODE));
    }

    /** Duyuru aktifse metni, değilse boş metin (REQ-SYS-01). */
    public String activeAnnouncement() {
        Map<String, String> values = values();
        return Boolean.parseBoolean(values.get(SystemSetting.ANNOUNCEMENT_ACTIVE))
            ? values.getOrDefault(SystemSetting.ANNOUNCEMENT_TEXT, "")
            : "";
    }

    /**
     * Önbelleği boşaltır. Transaction içindeyse bittiğinde (commit veya rollback) bir kez daha boşaltır:
     * arada başka bir istek henüz commit edilmemiş değişiklikten önceki değeri okumuş olabilir.
     */
    public void invalidate() {
        version.incrementAndGet();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    version.incrementAndGet();
                }
            });
        }
    }

    private Map<String, String> values() {
        Snapshot current = snapshot;
        if (current != null && current.version() == version.get()
                && System.nanoTime() - current.loadedAt() < TTL_NANOS) {
            return current.values();
        }
        long versionBeforeRead = version.get();
        Map<String, String> values = repository.findAll().stream()
            .collect(Collectors.toMap(SystemSetting::getKey, SystemSetting::getValue));
        snapshot = new Snapshot(values, versionBeforeRead, System.nanoTime());
        return values;
    }
}
