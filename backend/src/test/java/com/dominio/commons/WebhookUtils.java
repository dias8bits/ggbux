package com.dominio.commons;

import com.dominio.domain.order.Order;
import com.stripe.Stripe;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

public final class WebhookUtils {

    public static final String SECRET = "whsec_test_secret";

    private WebhookUtils() {
    }

    public static String paymentIntentEvent(String eventId, String type, Order order, long amount) {
        try (var stream = WebhookUtils.class.getResourceAsStream("/webhook/payment-intent-event.json")) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("{{eventId}}", eventId)
                    .replace("{{apiVersion}}", Stripe.API_VERSION)
                    .replace("{{type}}", type)
                    .replace("{{paymentIntentId}}", order.getStripePaymentIntentId())
                    .replace("{{orderId}}", order.getId().toString())
                    .replace("{{amount}}", String.valueOf(amount));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static String sign(String payload) {
        return sign(payload, SECRET);
    }

    public static String sign(String payload, String secret) {
        try {
            var timestamp = System.currentTimeMillis() / 1000;
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            var signature = HexFormat.of().formatHex(mac.doFinal((timestamp + "." + payload).getBytes(StandardCharsets.UTF_8)));
            return "t=" + timestamp + ",v1=" + signature;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
