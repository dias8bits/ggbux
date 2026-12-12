package com.dominio.gateway;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Base64;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.payment", name = "gateway", havingValue = "fake")
public class FakePixGateway implements PixGateway {

    private static final String QR_SVG = """
            <svg xmlns="http://www.w3.org/2000/svg" width="240" height="240" viewBox="0 0 240 240">
            <rect width="240" height="240" fill="#fff" stroke="#000" stroke-width="8"/>
            <text x="120" y="130" font-family="monospace" font-size="28" text-anchor="middle">PIX DEV</text>
            </svg>
            """;

    private final Clock clock;

    public FakePixGateway(Clock clock) {
        this.clock = clock;
        log.warn("using FAKE pix gateway, no real payments will be created");
    }

    @Override
    public PixCharge createCharge(PixChargeRequest request) {
        var image = "data:image/svg+xml;base64," + Base64.getEncoder().encodeToString(QR_SVG.getBytes(StandardCharsets.UTF_8));
        return new PixCharge(
                "pi_fake_" + request.orderId(),
                "00020126580014br.gov.bcb.pix0136fake-" + request.orderId() + "5204000053039865802BR6304FAKE",
                image,
                null,
                clock.instant().plusSeconds(15 * 60));
    }

    @Override
    public PaymentStatus retrieveStatus(String paymentIntentId) {
        return PaymentStatus.pending();
    }
}
