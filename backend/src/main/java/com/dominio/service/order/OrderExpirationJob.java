package com.dominio.service.order;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpirationJob {

    private final OrderService orderService;

    @Scheduled(fixedDelayString = "${app.expiration.interval}", initialDelayString = "${app.expiration.interval}")
    public void run() {
        var expired = orderService.expireOverdue();
        if (expired > 0) {
            log.info("expiration job expired {} orders", expired);
        }
    }
}
