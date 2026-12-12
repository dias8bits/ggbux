package com.dominio.controller.order;

import com.dominio.config.IntegrationTestConfig;
import com.dominio.domain.order.OrderStatus;
import com.dominio.gateway.PixCharge;
import com.dominio.gateway.PixChargeRequest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class CheckoutConcurrencyIT extends IntegrationTestConfig {

    @Test
    void concurrentCheckouts_neverOversellStock() throws Exception {
        openStore(10);
        when(pixGateway.createCharge(any())).thenAnswer(invocation -> {
            PixChargeRequest request = invocation.getArgument(0);
            return new PixCharge("pi_" + request.orderId(), "pix", "https://qr", null, Instant.now().plusSeconds(900));
        });

        int buyers = 25;
        var start = new CountDownLatch(1);
        var tasks = new ArrayList<Callable<Integer>>();
        for (int i = 0; i < buyers; i++) {
            var n = i;
            tasks.add(() -> {
                start.await();
                return given()
                        .contentType(ContentType.JSON)
                        .header("CF-Connecting-IP", "10.1.0." + n)
                        .body("""
                                {"quantity":1,"email":"buyer%d@test.com","discord":"buyer_%d","gameNick":"Buyer %d"}
                                """.formatted(n, n, n))
                        .post("/api/checkout")
                        .statusCode();
            });
        }

        try (var executor = Executors.newFixedThreadPool(buyers)) {
            var futures = tasks.stream().map(executor::submit).toList();
            start.countDown();
            var created = 0;
            var rejected = 0;
            for (var future : futures) {
                var status = future.get();
                if (status == 201) created++;
                if (status == 409) rejected++;
            }
            assertThat(created).isEqualTo(10);
            assertThat(rejected).isEqualTo(15);
        }

        assertThat(stock()).isZero();
        assertThat(orderRepository.countByStatus(OrderStatus.PENDING)).isEqualTo(10);
    }
}
