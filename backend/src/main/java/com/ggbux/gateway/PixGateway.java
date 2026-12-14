package com.ggbux.gateway;

public interface PixGateway {

    PixCharge createCharge(PixChargeRequest request);

    PaymentStatus retrieveStatus(String paymentIntentId);
}
