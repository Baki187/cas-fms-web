package com.casfms.dto;

import java.time.LocalDateTime;

import com.casfms.domain.SystemSetting;
import com.casfms.domain.User;

/** Sistem ayarı. updatedBy: son değiştirenin adı; hiç değiştirilmediyse null. */
public record SettingResponse(String key, String value, String updatedBy, LocalDateTime updatedAt) {

    public static SettingResponse from(SystemSetting setting) {
        User user = setting.getUpdatedBy();
        return new SettingResponse(setting.getKey(), setting.getValue(),
            user == null ? null : user.getFullName(), setting.getUpdatedAt());
    }
}
