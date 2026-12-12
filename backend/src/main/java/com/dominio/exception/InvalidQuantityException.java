package com.dominio.exception;

import org.springframework.http.HttpStatus;

public class InvalidQuantityException extends ApiException {

    public InvalidQuantityException(int min) {
        super(HttpStatus.BAD_REQUEST, "INVALID_QUANTITY", "Quantidade inválida", "A quantidade mínima é " + min);
    }
}
