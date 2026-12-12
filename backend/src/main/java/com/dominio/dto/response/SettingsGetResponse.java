package com.dominio.dto.response;

public record SettingsGetResponse(
        boolean open,
        long stock,
        long priceCentsPerUnit,
        int minQuantity,
        int maxQuantity,
        String closedMessage) {
}
