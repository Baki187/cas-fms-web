package com.casfms.service;

import java.util.Set;

import org.springframework.stereotype.Component;

import com.casfms.domain.Role;
import com.casfms.exception.ForbiddenException;

/**
 * Yetki hiyerarşisinin tek kaynağı (REQ-AUTH-05, REQ-USER-04).
 * SUPER_ADMIN her kullanıcıyı yönetir ve her rolü verir; ADMIN yalnızca PLANNER ve PILOT için yetkilidir.
 */
@Component
public class UserPermissionPolicy {

    /** ADMIN'in yönetebileceği ve atayabileceği roller. */
    static final Set<Role> MANAGED_BY_ADMIN = Set.of(Role.PLANNER, Role.PILOT);

    /** Hedef roldeki bir kullanıcı üzerinde işlem yapılabilir mi? */
    public void checkCanManage(Role actor, Role target) {
        if (!hasAuthorityOver(actor, target)) {
            throw new ForbiddenException("Bu kullanıcı üzerinde yetkiniz yok");
        }
    }

    /** Bu rol bir kullanıcıya verilebilir mi? */
    public void checkCanAssign(Role actor, Role newRole) {
        if (!hasAuthorityOver(actor, newRole)) {
            throw new ForbiddenException("Bu rolü atama yetkiniz yok");
        }
    }

    private boolean hasAuthorityOver(Role actor, Role role) {
        return switch (actor) {
            case SUPER_ADMIN -> true;
            case ADMIN -> MANAGED_BY_ADMIN.contains(role);
            case PLANNER, PILOT -> false;
        };
    }
}
