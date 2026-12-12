package com.dominio.exception;

import org.springframework.http.HttpStatus;

public class PaymentGatewayException extends ApiException {

    public PaymentGatewayException() {
        super(HttpStatus.BAD_GATEWAY, "PAYMENT_GATEWAY_ERROR", "Falha no pagamento", "Não foi possível gerar o Pix, tente novamente");
    }
}
