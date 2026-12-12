package com.dominio.service.security;

import com.dominio.config.AppProperties;
import com.dominio.dto.response.LoginPostResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@RequiredArgsConstructor
public class JwtService {

    public static final String TOKEN_VERSION_CLAIM = "ver";

    private final JwtEncoder encoder;
    private final AppProperties properties;
    private final Clock clock;

    public LoginPostResponse issue(String subject, long tokenVersion) {
        var now = clock.instant();
        var expiresAt = now.plus(properties.jwt().ttl());
        var claims = JwtClaimsSet.builder()
                .issuer("shop")
                .subject(subject)
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("scope", "admin")
                .claim(TOKEN_VERSION_CLAIM, tokenVersion)
                .build();
        var token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        return new LoginPostResponse(token.getTokenValue(), expiresAt);
    }
}
