package com.dominio.commons;

import com.dominio.domain.order.Order;
import com.dominio.domain.order.OrderStatus;

import java.time.Instant;
import java.util.UUID;

public final class OrderUtils {

    private OrderUtils() {
    }

    public static Order newOrder(OrderStatus status, int quantity, Instant expiresAt) {
        var id = UUID.randomUUID();
        return Order.builder()
                .id(id)
                .quantity(quantity)
                .amountCents(quantity * 50L)
                .email(id + "@test.com")
                .discord("buyer_1")
                .gameNick("Buyer")
                .status(status)
                .stripePaymentIntentId("pi_" + id)
                .pixCopyPaste("pix-code")
                .clientIp("10.0.0.1")
                .createdAt(Instant.now())
                .expiresAt(expiresAt)
                .build();
    }

    public static Order newPendingOrder(int quantity) {
        return newOrder(OrderStatus.PENDING, quantity, Instant.now().plusSeconds(900));
    }
}
