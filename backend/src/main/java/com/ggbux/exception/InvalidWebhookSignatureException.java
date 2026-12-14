package com.ggbux.exception;

import org.springframework.http.HttpStatus;

public class InvalidWebhookSignatureException extends ApiException {

    public InvalidWebhookSignatureException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_SIGNATURE", "Assinatura inválida", "Assinatura do webhook inválida");
    }
}
