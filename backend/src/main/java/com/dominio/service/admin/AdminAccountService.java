package com.dominio.service.admin;

import com.dominio.config.AppProperties;
import com.dominio.domain.admin.AdminAccount;
import com.dominio.dto.request.PasswordPutRequest;
import com.dominio.dto.response.LoginPostResponse;
import com.dominio.exception.BusinessException;
import com.dominio.exception.InvalidCurrentPasswordException;
import com.dominio.repository.admin.AdminAccountRepository;
import com.dominio.service.security.JwtService;
import com.dominio.service.security.RateLimitService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAccountService implements ApplicationRunner {

    private static final int BCRYPT_MAX_BYTES = 72;
    private static final PasswordEncoder NEW_HASH_ENCODER = new BCryptPasswordEncoder(12);

    private final AdminAccountRepository repository;
    private final AppProperties properties;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RateLimitService rateLimitService;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repository.existsById(AdminAccount.SINGLETON_ID)) {
            return;
        }
        var admin = properties.admin();
        repository.save(AdminAccount.builder()
                .id(AdminAccount.SINGLETON_ID)
                .username(admin.username())
                .passwordHash(admin.passwordHash())
                .tokenVersion(0)
                .build());
        log.info("admin account created from environment");
    }

    @Transactional(readOnly = true)
    public AdminAccount get() {
        return repository.get();
    }

    @Transactional
    public LoginPostResponse changePassword(PasswordPutRequest request, String clientIp) {
        rateLimitService.checkLoginAllowed(clientIp);

        var account = repository.get();
        if (!passwordEncoder.matches(request.currentPassword(), account.getPasswordHash())) {
            rateLimitService.registerLoginFailure(clientIp);
            log.warn("admin password change with wrong current password from {}", clientIp);
            throw new InvalidCurrentPasswordException();
        }
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new BusinessException("a nova senha é longa demais");
        }
        if (passwordEncoder.matches(request.newPassword(), account.getPasswordHash())) {
            throw new BusinessException("a nova senha deve ser diferente da atual");
        }

        account.setPasswordHash(NEW_HASH_ENCODER.encode(request.newPassword()));
        account.setTokenVersion(account.getTokenVersion() + 1);
        account.setPasswordChangedAt(clock.instant());
        log.info("admin password changed from {}, other sessions revoked", clientIp);
        return jwtService.issue(account.getUsername(), account.getTokenVersion());
    }
}
