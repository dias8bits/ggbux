package com.dominio.controller.payment;

import com.dominio.gateway.StripeWebhookParser;
import com.dominio.service.payment.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/webhooks/stripe")
@RequiredArgsConstructor
public class StripeWebhookController {

    private final StripeWebhookParser parser;
    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<Void> handle(@RequestBody byte[] body,
                                       @RequestHeader(value = "Stripe-Signature", required = false) String signature) {
        var event = parser.parse(new String(body, StandardCharsets.UTF_8), signature);
        paymentService.handle(event);
        return ResponseEntity.ok().build();
    }
}
