package com.casfms.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.Role;
import com.casfms.dto.LoginRequest;
import com.casfms.dto.UserResponse;
import com.casfms.exception.MaintenanceException;
import com.casfms.repository.UserRepository;

/**
 * Giriş iş mantığı. Hatalı bilgide BadCredentialsException, askıdaki hesapta DisabledException,
 * bakım modunda (SUPER_ADMIN dışında) MaintenanceException fırlar; bunlar GlobalExceptionHandler'da
 * 401 / 403 / 503'e çevrilir. Bakım kontrolü paroladan sonradır: yanlış parola her zaman 401 alır.
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final SystemSettingCache settings;

    public AuthService(AuthenticationManager authenticationManager, UserRepository userRepository,
                       SystemSettingCache settings) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.settings = settings;
    }

    public record LoginResult(Authentication authentication, UserResponse user) {
    }

    @Transactional(readOnly = true)
    public LoginResult login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(request.serviceNumber(), request.password()));
        UserResponse user = findUser(authentication.getName());
        if (user.role() != Role.SUPER_ADMIN && settings.isMaintenanceMode()) {
            throw new MaintenanceException();
        }
        return new LoginResult(authentication, user);
    }

    @Transactional(readOnly = true)
    public UserResponse findUser(String serviceNumber) {
        return userRepository.findByServiceNumber(serviceNumber)
            .map(UserResponse::from)
            .orElseThrow(() -> new IllegalStateException("Oturumdaki kullanıcı bulunamadı: " + serviceNumber));
    }
}
