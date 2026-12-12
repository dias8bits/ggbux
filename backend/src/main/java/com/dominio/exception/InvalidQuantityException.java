package com.dominio.exception;

import org.springframework.http.HttpStatus;

public class InvalidQuantityException extends ApiException {

    public InvalidQuantityException(int min, int max) {
        super(HttpStatus.BAD_REQUEST, "INVALID_QUANTITY", "Quantidade inválida", "A quantidade deve estar entre " + min + " e " + max);
    }
}
