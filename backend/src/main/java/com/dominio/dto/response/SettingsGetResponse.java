package com.dominio.dto.response;

public record SettingsGetResponse(
        boolean open,
        long stock,
        long priceCentsPerThousand,
        int minQuantity,
        String closedMessage) {
}
