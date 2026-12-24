package com.casfms.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.casfms.domain.Role;
import com.casfms.domain.User;

import jakarta.persistence.LockModeType;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByServiceNumber(String serviceNumber);

    boolean existsByServiceNumber(String serviceNumber);

    List<User> findByRoleAndActiveTrueOrderByFullName(Role role);

    List<User> findByRoleInOrderByServiceNumber(Collection<Role> roles);

    /** Bir roldeki aktif veya askıdaki kullanıcı sayısı. */
    record RoleCount(Role role, boolean active, long count) {
    }

    /** Rol ve duruma göre kullanıcı sayıları; hiç kullanıcısı olmayan grup sonuçta yer almaz (REQ-DASH-02). */
    @Query("SELECT new com.casfms.repository.UserRepository$RoleCount(u.role, u.active, COUNT(u)) FROM User u "
        + "GROUP BY u.role, u.active")
    List<RoleCount> countByRoleAndActive();

    /**
     * Satırları kilitleyerek okur (SELECT ... FOR UPDATE): iki süper yönetici aynı anda birbirini askıya almak
     * isterse ikinci istek birincinin bitmesini bekler ve güncel sayıyı görür (REQ-USER-05).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<User> findByRoleAndActiveTrueOrderById(Role role);
}
