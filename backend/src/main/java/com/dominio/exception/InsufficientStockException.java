package com.dominio.exception;

import org.springframework.http.HttpStatus;

public class InsufficientStockException extends ApiException {

    public InsufficientStockException(long available) {
        super(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Estoque insuficiente", "Estoque disponível: " + available);
    }
}
