package com.dominio.controller.order;

import com.dominio.commons.OrderUtils;
import com.dominio.config.IntegrationTestConfig;
import com.dominio.gateway.PixCharge;
import com.dominio.gateway.PixChargeRequest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class CheckoutSecurityIT extends IntegrationTestConfig {

    private static final String VALID = "{\"quantity\":1,\"email\":\"%s\",\"discord\":\"%s\",\"gameNick\":\"%s\"}";

    @ParameterizedTest
    @ValueSource(strings = {
            "' OR '1'='1",
            "x'; DROP TABLE orders; --",
            "\" OR 1=1 --",
            "1; SELECT pg_sleep(5)",
            "admin'/*",
            "<script>alert(1)</script>"})
    void injectionPayloads_areRejectedInEveryField(String payload) {
        var json = payload.replace("\\", "\\\\").replace("\"", "\\\"");

        checkout("10.2.0.1", VALID.formatted(json, "buyer_1", "Buyer")).statusCode(400)
                .body("code", equalTo("VALIDATION_ERROR"));
        checkout("10.2.0.1", VALID.formatted("buyer@test.com", json, "Buyer")).statusCode(400)
                .body("code", equalTo("VALIDATION_ERROR"));
        checkout("10.2.0.1", VALID.formatted("buyer@test.com", "buyer_1", json)).statusCode(400)
                .body("code", equalTo("VALIDATION_ERROR"));

        assertThat(orderRepository.count()).isZero();
        assertThat(stock()).isEqualTo(100);
    }

    @ParameterizedTest
    @ValueSource(strings = {"' OR '1'='1", "1 OR 1=1", "00000000-0000-0000-0000-000000000000' --"})
    void injectionInOrderId_isRejected(String payload) {
        saveOrder(OrderUtils.newPendingOrder(1));

        given().urlEncodingEnabled(true).get("/api/orders/{id}", payload).then().statusCode(400);
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    void injectionInAdminStatusFilter_isRejected() {
        var token = given().contentType(ContentType.JSON)
                .header("CF-Connecting-IP", "10.2.0.9")
                .body("{\"username\":\"admin\",\"password\":\"admin\"}")
                .post("/api/admin/login")
                .then().extract().<String>path("token");

        given().header("Authorization", "Bearer " + token)
                .queryParam("status", "PAID' OR '1'='1")
                .get("/api/admin/orders")
                .then().statusCode(400);
    }

    @Test
    void checkout_isRateLimitedPerIp() {
        when(pixGateway.createCharge(any())).thenAnswer(invocation -> {
            PixChargeRequest request = invocation.getArgument(0);
            return new PixCharge("pi_" + request.orderId(), "pix", "https://qr", null, Instant.now().plusSeconds(900));
        });

        for (int i = 0; i < 5; i++) {
            checkout("10.3.0.1", VALID.formatted("rate" + i + "@test.com", "buyer_1", "Buyer"))
                    .statusCode(org.hamcrest.Matchers.oneOf(201, 409));
        }

        checkout("10.3.0.1", VALID.formatted("rate9@test.com", "buyer_1", "Buyer"))
                .statusCode(429)
                .header("Retry-After", notNullValue())
                .body("code", equalTo("TOO_MANY_REQUESTS"));
    }

    @Test
    void publicOrder_neverExposesBuyerData() {
        var order = saveOrder(OrderUtils.newPendingOrder(1));

        given().get("/api/orders/{id}", order.getId()).then()
                .statusCode(200)
                .body("$", not(hasKey("email")))
                .body("$", not(hasKey("discord")))
                .body("$", not(hasKey("gameNick")))
                .body("$", not(hasKey("clientIp")))
                .body("$", not(hasKey("stripePaymentIntentId")));
    }

    private io.restassured.response.ValidatableResponse checkout(String ip, String body) {
        return given().contentType(ContentType.JSON)
                .header("CF-Connecting-IP", ip)
                .body(body)
                .post("/api/checkout")
                .then();
    }
}
