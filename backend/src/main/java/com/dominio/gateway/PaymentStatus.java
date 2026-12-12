package com.dominio.gateway;

public record PaymentStatus(State state, long amountReceived) {

    public enum State {
        SUCCEEDED,
        FAILED,
        PENDING
    }

    public static PaymentStatus pending() {
        return new PaymentStatus(State.PENDING, 0);
    }
}
