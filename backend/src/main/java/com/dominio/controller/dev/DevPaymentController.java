package com.dominio.controller.dev;

import com.dominio.gateway.PaymentEvent;
import com.dominio.service.order.OrderService;
import com.dominio.service.payment.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Profile("dev")
@RestController
@RequestMapping("/api/dev/orders/{id}")
@RequiredArgsConstructor
public class DevPaymentController {

    private final OrderService orderService;
    private final PaymentService paymentService;

    @PostMapping("/pay")
    public ResponseEntity<Void> pay(@PathVariable UUID id) {
        var order = orderService.findByIdOrElseThrow(id);
        paymentService.handle(event(order.getId(), order.getStripePaymentIntentId(), PaymentEvent.Kind.SUCCEEDED,
                order.getAmountCents()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/fail")
    public ResponseEntity<Void> fail(@PathVariable UUID id) {
        var order = orderService.findByIdOrElseThrow(id);
        paymentService.handle(event(order.getId(), order.getStripePaymentIntentId(), PaymentEvent.Kind.FAILED, 0));
        return ResponseEntity.noContent().build();
    }

    private PaymentEvent event(UUID orderId, String paymentIntentId, PaymentEvent.Kind kind, long amount) {
        return new PaymentEvent("evt_dev_" + UUID.randomUUID(), "dev." + kind.name().toLowerCase(), kind,
                paymentIntentId, orderId, amount);
    }
}
