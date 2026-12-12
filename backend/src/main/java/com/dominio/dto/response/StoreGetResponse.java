package com.dominio.dto.response;

public record StoreGetResponse(
        boolean open,
        long stock,
        long priceCentsPerThousand,
        int minQuantity,
        String closedMessage) {
}
