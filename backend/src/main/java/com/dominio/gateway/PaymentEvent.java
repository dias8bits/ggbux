package com.dominio.gateway;

import java.util.UUID;

public record PaymentEvent(
        String eventId,
        String type,
        Kind kind,
        String paymentIntentId,
        UUID orderId,
        long amountReceived) {

    public enum Kind {
        SUCCEEDED,
        FAILED,
        IGNORED
    }
}
