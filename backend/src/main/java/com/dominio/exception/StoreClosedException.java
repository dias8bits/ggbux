package com.dominio.exception;

import org.springframework.http.HttpStatus;

public class StoreClosedException extends ApiException {

    public StoreClosedException(String closedMessage) {
        super(HttpStatus.CONFLICT, "STORE_CLOSED", "Loja fechada", closedMessage);
    }
}
