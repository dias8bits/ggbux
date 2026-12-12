package com.dominio.gateway;

public interface PixGateway {

    PixCharge createCharge(PixChargeRequest request);

    PaymentStatus retrieveStatus(String paymentIntentId);
}
