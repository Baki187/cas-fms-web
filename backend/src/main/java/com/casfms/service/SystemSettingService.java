package com.casfms.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.AuditLog;
import com.casfms.domain.SystemSetting;
import com.casfms.domain.Timestamps;
import com.casfms.domain.User;
import com.casfms.dto.SettingResponse;
import com.casfms.exception.InvalidFieldException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.AuditLogRepository;
import com.casfms.repository.SystemSettingRepository;
import com.casfms.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/** Sistem ayarlarının listelenmesi ve değiştirilmesi (REQ-SYS-01..03). */
@Service
@RequiredArgsConstructor
@Transactional
public class SystemSettingService {

    static final String SETTING_CHANGED = "SETTING_CHANGED";
    static final int MAX_ANNOUNCEMENT_LENGTH = 200;

    private final SystemSettingRepository settingRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final SystemSettingCache cache;
    private final SessionService sessionService;

    @Transactional(readOnly = true)
    public List<SettingResponse> list() {
        return settingRepository.findAllByOrderByKey().stream().map(SettingResponse::from).toList();
    }

    /** Değer gerçekten değişiyorsa eski ve yeni değer denetim kaydına yazılır (REQ-SYS-03). Bakım modu açılırsa oturumlar sonlandırılır. */
    public SettingResponse update(String key, String newValue, String actorServiceNumber) {
        SystemSetting setting = settingRepository.findByKey(key)
            .orElseThrow(() -> new NotFoundException("Ayar bulunamadı"));
        validate(key, newValue);

        String oldValue = setting.getValue();
        if (!oldValue.equals(newValue)) {
            User actor = userRepository.findByServiceNumber(actorServiceNumber)
                .orElseThrow(() -> new IllegalStateException("Oturumdaki kullanıcı bulunamadı"));
            setting.setValue(newValue);
            setting.setUpdatedBy(actor);
            setting.setUpdatedAt(Timestamps.now());
            audit(actor, key, oldValue, newValue);
            cache.invalidate();
            if (key.equals(SystemSetting.MAINTENANCE_MODE) && Boolean.parseBoolean(newValue)) {
                sessionService.terminateAllExceptSuperAdmins();
            }
        }
        return SettingResponse.from(setting);
    }

    private void validate(String key, String value) {
        if (key.equals(SystemSetting.ANNOUNCEMENT_TEXT)) {
            if (value.length() > MAX_ANNOUNCEMENT_LENGTH) {
                throw new InvalidFieldException("value", "Duyuru metni en fazla 200 karakter olabilir");
            }
        } else if (!value.equals("true") && !value.equals("false")) {
            throw new InvalidFieldException("value", "Değer yalnızca \"true\" veya \"false\" olabilir");
        }
    }

    private void audit(User actor, String key, String oldValue, String newValue) {
        AuditLog entry = new AuditLog();
        entry.setActor(actor);
        entry.setAction(SETTING_CHANGED);
        entry.setSettingKey(key);
        entry.setOldValue(oldValue);
        entry.setNewValue(newValue);
        auditLogRepository.save(entry);
    }
}
