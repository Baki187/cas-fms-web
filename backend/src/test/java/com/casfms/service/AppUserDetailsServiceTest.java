package com.casfms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.casfms.domain.Role;
import com.casfms.domain.User;
import com.casfms.repository.UserRepository;

/** Unit + Mockito: UserRepository taklit edilir, veritabanı kullanılmaz. */
@ExtendWith(MockitoExtension.class)
class AppUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AppUserDetailsService service;

    private static User user(String serviceNumber, Role role, boolean active) {
        User user = new User();
        user.setServiceNumber(serviceNumber);
        user.setPasswordHash("$2a$10$hash");
        user.setFullName("Test Kullanıcı");
        user.setRank("Ütğm.");
        user.setRole(role);
        user.setActive(active);
        return user;
    }

    @Test
    @Tag("REQ-AUTH-01")
    @DisplayName("REQ-AUTH-01: Aktif kullanıcı sicil no ile yüklenir, enabled ve rolü ROLE_ önekli yetki olur")
    void activeUserIsEnabled() {
        when(userRepository.findByServiceNumber("200001"))
            .thenReturn(Optional.of(user("200001", Role.PLANNER, true)));

        UserDetails details = service.loadUserByUsername("200001");

        assertThat(details.getUsername()).isEqualTo("200001");
        assertThat(details.getPassword()).isEqualTo("$2a$10$hash");
        assertThat(details.isEnabled()).isTrue();
        assertThat(AuthorityUtils.authorityListToSet(details.getAuthorities())).containsExactly("ROLE_PLANNER");
    }

    @Test
    @Tag("REQ-AUTH-02")
    @DisplayName("REQ-AUTH-02: Askıdaki kullanıcı (active = false) disabled olarak yüklenir")
    void suspendedUserIsDisabled() {
        when(userRepository.findByServiceNumber("300003"))
            .thenReturn(Optional.of(user("300003", Role.PILOT, false)));

        UserDetails details = service.loadUserByUsername("300003");

        assertThat(details.isEnabled()).isFalse();
    }

    @Test
    @Tag("REQ-AUTH-01")
    @DisplayName("REQ-AUTH-01: Bulunamayan sicil no UsernameNotFoundException fırlatır")
    void unknownUserThrows() {
        when(userRepository.findByServiceNumber("999999")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("999999"));
    }
}
