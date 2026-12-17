package com.casfms.service;

import java.util.EnumSet;
import java.util.Set;

import com.casfms.domain.Mission;
import com.casfms.domain.MissionStatus;
import com.casfms.exception.BusinessRuleException;
import com.casfms.exception.ForbiddenException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.MissionRepository;

/**
 * Görev sahipliği (planlamacı yalnızca kendi görevine erişir) ve düzenlenebilirlik kuralları
 * (REQ-MSN-01, REQ-FLOW-04). Görev alt kaynaklarını değiştiren tüm servisler bunu kullanır.
 */
final class MissionAccess {

    static final String FORBIDDEN = "Bu göreve erişim yetkiniz yok";
    static final String NOT_FOUND = "Görev bulunamadı";
    static final String NOT_EDITABLE = "İncelemedeki veya onaylanmış görev değiştirilemez";

    /** Yalnızca bu durumlardaki görev güncellenebilir, silinebilir ve alt kaynakları değiştirilebilir. */
    static final Set<MissionStatus> EDITABLE_STATUSES = EnumSet.of(MissionStatus.DRAFT, MissionStatus.REVISION_REQUESTED);

    private MissionAccess() {
    }

    /** Görevi bulur; yoksa 404, başka planlamacıya aitse 403. */
    static Mission findOwned(MissionRepository repository, Long missionId, String serviceNumber) {
        Mission mission = repository.findById(missionId)
            .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!mission.getPlanner().getServiceNumber().equals(serviceNumber)) {
            throw new ForbiddenException(FORBIDDEN);
        }
        return mission;
    }

    /**
     * Pilotun görevi (REQ-FLOW-02): yoksa 404; kendisine atanmamışsa 403; kendisinin ama DRAFT ise 404
     * (taslak pilota hiç gönderilmemiştir, varlığı da gösterilmez).
     */
    static Mission findAssigned(MissionRepository repository, Long missionId, String serviceNumber) {
        Mission mission = findAssignedAnyStatus(repository, missionId, serviceNumber);
        if (mission.getStatus() == MissionStatus.DRAFT) {
            throw new NotFoundException(NOT_FOUND);
        }
        return mission;
    }

    /**
     * Yalnızca atama kontrolü (yoksa 404, başka pilotunsa 403); durum çağırana bırakılır. Karar ve uçuş kartı
     * bunu kullanır: uygun olmayan her durum, DRAFT dahil, 422 ile reddedilir.
     */
    static Mission findAssignedAnyStatus(MissionRepository repository, Long missionId, String serviceNumber) {
        Mission mission = repository.findById(missionId)
            .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (mission.getPilot() == null || !mission.getPilot().getServiceNumber().equals(serviceNumber)) {
            throw new ForbiddenException(FORBIDDEN);
        }
        return mission;
    }

    /** Sahiplik + düzenlenebilirlik. İnceleme veya onay aşamasındaki görev için 422. */
    static Mission findEditable(MissionRepository repository, Long missionId, String serviceNumber) {
        Mission mission = findOwned(repository, missionId, serviceNumber);
        if (!EDITABLE_STATUSES.contains(mission.getStatus())) {
            throw new BusinessRuleException(NOT_EDITABLE);
        }
        return mission;
    }
}
