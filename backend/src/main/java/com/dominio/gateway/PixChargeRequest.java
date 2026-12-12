package com.dominio.gateway;

import java.util.UUID;

public record PixChargeRequest(UUID orderId, long amountCents, String email, String description) {
}
