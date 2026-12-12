package com.dominio.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("app")
public record AppProperties(
        @NotBlank String storeOrigin,
        @Valid @NotNull Admin admin,
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Payment payment,
        @NotNull Stripe stripe,
        @Valid @NotNull Limits limits,
        @Valid @NotNull Expiration expiration) {

    public record Admin(@NotBlank String username, @NotBlank String passwordHash) {
    }

    public record Jwt(@NotBlank @Size(min = 32) String secret, @NotNull Duration ttl) {
    }

    public record Payment(@NotBlank String gateway, @NotNull Duration pixExpiresAfter) {
    }

    public record Stripe(String secretKey, String webhookSecret) {
    }

    public record Limits(@Positive int pendingPerEmail, @Positive int pendingPerIp) {
    }

    public record Expiration(@NotNull Duration interval, @NotNull Duration grace) {
    }
}
