package com.casfms.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.AuditLog;
import com.casfms.domain.Role;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @EntityGraph(attributePaths = {"actor", "targetUser"})
    List<AuditLog> findAllByOrderByCreatedAtDescIdDesc();

    @EntityGraph(attributePaths = {"actor", "targetUser"})
    List<AuditLog> findTop10ByOrderByCreatedAtDescIdDesc();

    /** Hedef kullanıcısı (şu anki rolüyle) verilen rollerden birinde olan kayıtlar; hedefsiz kayıtlar gelmez. */
    @EntityGraph(attributePaths = {"actor", "targetUser"})
    List<AuditLog> findByTargetUserRoleInOrderByCreatedAtDescIdDesc(Collection<Role> roles);

    @EntityGraph(attributePaths = {"actor", "targetUser"})
    List<AuditLog> findTop10ByTargetUserRoleInOrderByCreatedAtDescIdDesc(Collection<Role> roles);
}
