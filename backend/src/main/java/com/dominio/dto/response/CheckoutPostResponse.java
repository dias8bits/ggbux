package com.dominio.dto.response;

import com.dominio.domain.order.OrderStatus;

import java.time.Instant;
import java.util.UUID;

public record CheckoutPostResponse(
        UUID id,
        OrderStatus status,
        int quantity,
        long amountCents,
        String pixCopyPaste,
        String pixQrImageUrl,
        String pixHostedInstructionsUrl,
        Instant expiresAt) {
}
