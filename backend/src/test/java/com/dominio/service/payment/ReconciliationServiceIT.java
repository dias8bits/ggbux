package com.dominio.service.payment;

import com.dominio.commons.OrderUtils;
import com.dominio.config.IntegrationTestConfig;
import com.dominio.domain.order.OrderStatus;
import com.dominio.exception.PaymentGatewayException;
import com.dominio.gateway.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ReconciliationServiceIT extends IntegrationTestConfig {

    @Autowired
    private ReconciliationService reconciliationService;

    @Test
    void reconcile_appliesRealPaymentStatusToPendingOrders() {
        openStore(50);
        var paid = saveOrder(OrderUtils.newPendingOrder(10));
        var failed = saveOrder(OrderUtils.newPendingOrder(10));
        var stillPending = saveOrder(OrderUtils.newPendingOrder(10));
        var unreachable = saveOrder(OrderUtils.newPendingOrder(10));

        when(pixGateway.retrieveStatus(paid.getStripePaymentIntentId()))
                .thenReturn(new PaymentStatus(PaymentStatus.State.SUCCEEDED, paid.getAmountCents()));
        when(pixGateway.retrieveStatus(failed.getStripePaymentIntentId()))
                .thenReturn(new PaymentStatus(PaymentStatus.State.FAILED, 0));
        when(pixGateway.retrieveStatus(stillPending.getStripePaymentIntentId()))
                .thenReturn(PaymentStatus.pending());
        when(pixGateway.retrieveStatus(unreachable.getStripePaymentIntentId()))
                .thenThrow(new PaymentGatewayException());

        reconciliationService.reconcile();

        assertThat(statusOf(paid.getId())).isEqualTo(OrderStatus.PAID);
        assertThat(statusOf(failed.getId())).isEqualTo(OrderStatus.EXPIRED);
        assertThat(statusOf(stillPending.getId())).isEqualTo(OrderStatus.PENDING);
        assertThat(statusOf(unreachable.getId())).isEqualTo(OrderStatus.PENDING);
        assertThat(stock()).isEqualTo(60);
    }
}
