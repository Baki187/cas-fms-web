package com.casfms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Sicil no + parola doğrulaması.
 *
 * Spring varsayılan olarak "hesap devre dışı mı?" kontrolünü parola kontrolünden ÖNCE yapar; bu durumda
 * askıdaki bir hesap yanlış parolayla bile "Hesap askıya alınmış" cevabı alır ve hesabın varlığı sızar.
 * Burada sıra değiştirildi: önce parola doğrulanır, sonra askı durumu kontrol edilir.
 * → Yanlış parola: her zaman 401. Askıdaki hesap + doğru parola: 403 (REQ-AUTH-02).
 *
 * SecurityConfig'ten ayrı tutuldu ki @WebMvcTest dilimleri veritabanı bileşenlerine ihtiyaç duymasın.
 */
@Configuration
public class AuthenticationConfig {

    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        provider.setPreAuthenticationChecks(user -> { });
        provider.setPostAuthenticationChecks(user -> {
            if (!user.isEnabled()) {
                throw new DisabledException("Hesap askıya alınmış");
            }
        });
        return new ProviderManager(provider);
    }
}
