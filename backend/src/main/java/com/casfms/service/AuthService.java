package com.casfms.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.dto.LoginRequest;
import com.casfms.dto.UserResponse;
import com.casfms.repository.UserRepository;

/**
 * Giriş iş mantığı. Hatalı bilgide BadCredentialsException, askıdaki hesapta DisabledException fırlar;
 * bunlar GlobalExceptionHandler'da 401 / 403'e çevrilir.
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;

    public AuthService(AuthenticationManager authenticationManager, UserRepository userRepository) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
    }

    public record LoginResult(Authentication authentication, UserResponse user) {
    }

    @Transactional(readOnly = true)
    public LoginResult login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(request.serviceNumber(), request.password()));
        return new LoginResult(authentication, findUser(authentication.getName()));
    }

    @Transactional(readOnly = true)
    public UserResponse findUser(String serviceNumber) {
        return userRepository.findByServiceNumber(serviceNumber)
            .map(UserResponse::from)
            .orElseThrow(() -> new IllegalStateException("Oturumdaki kullanıcı bulunamadı: " + serviceNumber));
    }
}
