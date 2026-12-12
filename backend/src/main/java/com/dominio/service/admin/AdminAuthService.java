package com.dominio.service.admin;

import com.dominio.dto.request.LoginPostRequest;
import com.dominio.dto.response.LoginPostResponse;
import com.dominio.exception.InvalidCredentialsException;
import com.dominio.service.security.JwtService;
import com.dominio.service.security.RateLimitService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private final AdminAccountService accountService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RateLimitService rateLimitService;

    public LoginPostResponse login(LoginPostRequest request, String clientIp) {
        rateLimitService.checkLoginAllowed(clientIp);

        var account = accountService.get();
        var usernameMatches = MessageDigest.isEqual(
                request.username().getBytes(StandardCharsets.UTF_8), account.getUsername().getBytes(StandardCharsets.UTF_8));
        var passwordMatches = passwordEncoder.matches(request.password(), account.getPasswordHash());
        if (!usernameMatches || !passwordMatches) {
            rateLimitService.registerLoginFailure(clientIp);
            log.warn("failed admin login from {}", clientIp);
            throw new InvalidCredentialsException();
        }

        rateLimitService.resetLogin(clientIp);
        log.info("admin logged in from {}", clientIp);
        return jwtService.issue(account.getUsername(), account.getTokenVersion());
    }
}
