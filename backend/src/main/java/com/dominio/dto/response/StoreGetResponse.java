package com.dominio.dto.response;

public record StoreGetResponse(
        boolean open,
        long stock,
        long priceCentsPerUnit,
        int minQuantity,
        int maxQuantity,
        String closedMessage) {
}
