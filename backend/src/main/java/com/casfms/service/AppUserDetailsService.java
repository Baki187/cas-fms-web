package com.casfms.service;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.casfms.domain.User;
import com.casfms.repository.UserRepository;

/**
 * Spring Security için kullanıcı yükleyici (REQ-AUTH-01, REQ-AUTH-02, REQ-AUTH-03).
 * - Kullanıcı sicil numarasıyla bulunur.
 * - active = false ise hesap devre dışı (disabled) sayılır.
 * - Rol, "ROLE_SUPER_ADMIN" / "ROLE_ADMIN" / "ROLE_PLANNER" / "ROLE_PILOT" yetkisine çevrilir.
 */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public AppUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String serviceNumber) {
        User user = userRepository.findByServiceNumber(serviceNumber)
            .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı"));

        return org.springframework.security.core.userdetails.User
            .withUsername(user.getServiceNumber())
            .password(user.getPasswordHash())
            .roles(user.getRole().name())          // "ROLE_" ön eki otomatik eklenir
            .disabled(!user.isActive())
            .build();
    }
}
