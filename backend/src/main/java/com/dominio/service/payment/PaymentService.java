package com.dominio.service.payment;

import com.dominio.gateway.PaymentEvent;
import com.dominio.repository.payment.ProcessedWebhookEventRepository;
import com.dominio.service.order.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final ProcessedWebhookEventRepository processedEventRepository;
    private final OrderService orderService;
    private final Clock clock;

    @Transactional
    public void handle(PaymentEvent event) {
        if (processedEventRepository.insertIfAbsent(event.eventId(), event.type(), clock.instant()) == 0) {
            log.info("webhook event {} already processed", event.eventId());
            return;
        }

        log.info("processing webhook event {} ({})", event.eventId(), event.type());
        switch (event.kind()) {
            case SUCCEEDED -> orderService.confirmPayment(event.orderId(), event.paymentIntentId(), event.amountReceived());
            case FAILED -> orderService.failPayment(event.orderId(), event.paymentIntentId());
            case IGNORED -> log.debug("ignoring webhook type {}", event.type());
        }
    }
}
