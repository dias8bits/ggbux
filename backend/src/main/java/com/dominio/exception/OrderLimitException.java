package com.dominio.exception;

import org.springframework.http.HttpStatus;

public class OrderLimitException extends ApiException {

    public OrderLimitException(String detail) {
        super(HttpStatus.CONFLICT, "ORDER_LIMIT", "Limite de pedidos", detail);
    }
}
