package com.dominio.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.time.Duration;

@Getter
public class TooManyRequestsException extends ApiException {

    private final Duration retryAfter;

    public TooManyRequestsException(Duration retryAfter) {
        super(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_REQUESTS", "Muitas tentativas",
                "Muitas tentativas, aguarde antes de tentar novamente");
        this.retryAfter = retryAfter;
    }
}
