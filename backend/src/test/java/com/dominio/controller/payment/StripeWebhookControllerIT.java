package com.dominio.controller.payment;

import com.dominio.commons.OrderUtils;
import com.dominio.commons.WebhookUtils;
import com.dominio.config.IntegrationTestConfig;
import com.dominio.domain.order.OrderStatus;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

class StripeWebhookControllerIT extends IntegrationTestConfig {

    @Test
    void succeededEvent_marksOrderAsPaid() {
        var order = saveOrder(OrderUtils.newPendingOrder(10));
        var payload = WebhookUtils.paymentIntentEvent("evt_paid", "payment_intent.succeeded", order, order.getAmountCents());

        send(payload, WebhookUtils.sign(payload)).statusCode(200);

        assertThat(statusOf(order.getId())).isEqualTo(OrderStatus.PAID);
        assertThat(processedEventRepository.existsById("evt_paid")).isTrue();
    }

    @Test
    void duplicatedEvent_isProcessedOnlyOnce() {
        openStore(50);
        var order = saveOrder(OrderUtils.newPendingOrder(10));
        var payload = WebhookUtils.paymentIntentEvent("evt_dup", "payment_intent.payment_failed", order, 0);

        send(payload, WebhookUtils.sign(payload)).statusCode(200);
        send(payload, WebhookUtils.sign(payload)).statusCode(200);

        assertThat(statusOf(order.getId())).isEqualTo(OrderStatus.EXPIRED);
        assertThat(stock()).isEqualTo(60);
        assertThat(processedEventRepository.count()).isEqualTo(1);
    }

    @Test
    void invalidSignature_isRejected() {
        var order = saveOrder(OrderUtils.newPendingOrder(10));
        var payload = WebhookUtils.paymentIntentEvent("evt_bad", "payment_intent.succeeded", order, order.getAmountCents());

        send(payload, WebhookUtils.sign(payload, "whsec_wrong")).statusCode(400);
        send(payload, null).statusCode(400);

        assertThat(statusOf(order.getId())).isEqualTo(OrderStatus.PENDING);
        assertThat(processedEventRepository.count()).isZero();
    }

    @Test
    void paymentAfterExpiration_reservesStockAgain() {
        openStore(50);
        var order = saveOrder(OrderUtils.newOrder(OrderStatus.EXPIRED, 10, Instant.now().minusSeconds(600)));
        var payload = WebhookUtils.paymentIntentEvent("evt_late", "payment_intent.succeeded", order, order.getAmountCents());

        send(payload, WebhookUtils.sign(payload)).statusCode(200);

        assertThat(statusOf(order.getId())).isEqualTo(OrderStatus.PAID);
        assertThat(stock()).isEqualTo(40);
    }

    @Test
    void paymentAfterExpirationWithoutStock_needsRefund() {
        openStore(5);
        var order = saveOrder(OrderUtils.newOrder(OrderStatus.EXPIRED, 10, Instant.now().minusSeconds(600)));
        var payload = WebhookUtils.paymentIntentEvent("evt_late2", "payment_intent.succeeded", order, order.getAmountCents());

        send(payload, WebhookUtils.sign(payload)).statusCode(200);

        assertThat(statusOf(order.getId())).isEqualTo(OrderStatus.NEEDS_REFUND);
        assertThat(stock()).isEqualTo(5);
    }

    private io.restassured.response.ValidatableResponse send(String payload, String signature) {
        var request = given().contentType(ContentType.JSON).body(payload);
        if (signature != null) {
            request.header("Stripe-Signature", signature);
        }
        return request.post("/api/webhooks/stripe").then();
    }
}
