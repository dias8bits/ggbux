package com.dominio.exception;

import org.springframework.http.HttpStatus;

public class BusinessException extends ApiException {

    public BusinessException(String detail) {
        super(HttpStatus.UNPROCESSABLE_CONTENT, "BUSINESS_RULE", "Operação inválida", detail);
    }
}
