package com.dominio.service.order;

import com.dominio.commons.OrderUtils;
import com.dominio.config.IntegrationTestConfig;
import com.dominio.domain.order.OrderStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class OrderExpirationJobIT extends IntegrationTestConfig {

    @Autowired
    private OrderExpirationJob job;

    @Test
    void run_expiresOnlyOrdersPastGracePeriodAndReturnsStock() {
        openStore(50);
        var overdue = saveOrder(OrderUtils.newOrder(OrderStatus.PENDING, 10, Instant.now().minusSeconds(120)));
        var withinGrace = saveOrder(OrderUtils.newOrder(OrderStatus.PENDING, 10, Instant.now().minusSeconds(20)));
        var active = saveOrder(OrderUtils.newPendingOrder(10));

        job.run();

        assertThat(statusOf(overdue.getId())).isEqualTo(OrderStatus.EXPIRED);
        assertThat(statusOf(withinGrace.getId())).isEqualTo(OrderStatus.PENDING);
        assertThat(statusOf(active.getId())).isEqualTo(OrderStatus.PENDING);
        assertThat(stock()).isEqualTo(60);
    }
}
