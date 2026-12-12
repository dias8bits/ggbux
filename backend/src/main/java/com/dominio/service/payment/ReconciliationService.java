package com.dominio.service.payment;

import com.dominio.domain.order.OrderStatus;
import com.dominio.gateway.PixGateway;
import com.dominio.repository.order.OrderRepository;
import com.dominio.service.order.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReconciliationService {

    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final PixGateway pixGateway;

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(fixedDelayString = "${app.reconciliation.interval}", initialDelayString = "${app.reconciliation.interval}")
    public void reconcile() {
        var pending = orderRepository.findByStatus(OrderStatus.PENDING);
        if (pending.isEmpty()) {
            return;
        }

        log.debug("reconciling {} pending orders", pending.size());
        for (var order : pending) {
            if (order.getStripePaymentIntentId() == null) {
                continue;
            }
            try {
                var status = pixGateway.retrieveStatus(order.getStripePaymentIntentId());
                if (status == null) {
                    continue;
                }
                switch (status.state()) {
                    case SUCCEEDED -> orderService.confirmPayment(order.getId(), order.getStripePaymentIntentId(), status.amountReceived());
                    case FAILED -> orderService.failPayment(order.getId(), order.getStripePaymentIntentId());
                    case PENDING -> log.debug("order {} still pending", order.getId());
                }
            } catch (RuntimeException e) {
                log.error("could not reconcile order {}: {}", order.getId(), e.getMessage());
            }
        }
    }
}
