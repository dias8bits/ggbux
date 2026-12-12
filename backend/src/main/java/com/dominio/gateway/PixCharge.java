package com.dominio.gateway;

import java.time.Instant;

public record PixCharge(
        String paymentIntentId,
        String copyPaste,
        String qrImageUrl,
        String hostedInstructionsUrl,
        Instant expiresAt) {
}
