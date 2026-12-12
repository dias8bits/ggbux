package com.dominio.dto.response;

import com.dominio.domain.order.OrderStatus;

import java.time.Instant;
import java.util.UUID;

public record AdminOrderGetResponse(
        UUID id,
        OrderStatus status,
        int quantity,
        long amountCents,
        String email,
        String discord,
        String gameNick,
        Instant createdAt,
        Instant expiresAt,
        Instant paidAt,
        Instant deliveredAt,
        String orderUrl) {
}
