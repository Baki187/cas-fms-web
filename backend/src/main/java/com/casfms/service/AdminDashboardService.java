package com.casfms.service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.Role;
import com.casfms.domain.SystemSetting;
import com.casfms.dto.AdminDashboardResponse;
import com.casfms.dto.SuperAdminDashboardResponse;
import com.casfms.dto.SuperAdminDashboardResponse.UserCount;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.AircraftTypeRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.MunitionRepository;
import com.casfms.repository.SystemSettingRepository;
import com.casfms.repository.ThreatTypeRepository;
import com.casfms.repository.UserRepository;
import com.casfms.repository.UserRepository.RoleCount;

import lombok.RequiredArgsConstructor;

/** Süper yönetici ve yönetici panoları (REQ-DASH-01, REQ-DASH-02). Değerler her istekte veritabanından hesaplanır. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final SystemSettingRepository settingRepository;
    private final AircraftTypeRepository aircraftTypeRepository;
    private final AircraftRepository aircraftRepository;
    private final MunitionRepository munitionRepository;
    private final ThreatTypeRepository threatTypeRepository;
    private final HardpointRepository hardpointRepository;
    private final UserAdminService userAdminService;

    public SuperAdminDashboardResponse superAdmin(String serviceNumber) {
        List<RoleCount> counts = userRepository.countByRoleAndActive();
        List<UserCount> userCounts = Arrays.stream(Role.values())
            .map(role -> new UserCount(role, count(counts, role, true), count(counts, role, false)))
            .toList();
        // SystemSettingCache değil: pano, veritabanındaki anlık değeri gösterir
        Map<String, String> settings = settingRepository.findAll().stream()
            .collect(Collectors.toMap(SystemSetting::getKey, SystemSetting::getValue));
        return new SuperAdminDashboardResponse(userCounts,
            Boolean.parseBoolean(settings.get(SystemSetting.MAINTENANCE_MODE)),
            Boolean.parseBoolean(settings.get(SystemSetting.ANNOUNCEMENT_ACTIVE)),
            settings.getOrDefault(SystemSetting.ANNOUNCEMENT_TEXT, ""),
            userAdminService.recentAuditLogs(serviceNumber));
    }

    public AdminDashboardResponse admin(String serviceNumber) {
        return new AdminDashboardResponse(
            aircraftTypeRepository.count(),
            aircraftRepository.count(),
            munitionRepository.count(),
            threatTypeRepository.count(),
            hardpointRepository.countWithoutCompatibleMunition(),
            userAdminService.recentAuditLogs(serviceNumber));
    }

    private static long count(List<RoleCount> counts, Role role, boolean active) {
        return counts.stream()
            .filter(c -> c.role() == role && c.active() == active)
            .mapToLong(RoleCount::count)
            .sum();
    }
}
