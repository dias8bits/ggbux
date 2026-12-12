package com.dominio.gateway;

import com.dominio.config.AppProperties;
import com.dominio.exception.InvalidWebhookSignatureException;
import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.PaymentIntent;
import com.stripe.model.StripeObject;
import com.stripe.net.Webhook;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
public class StripeWebhookParser {

    private final String webhookSecret;

    public StripeWebhookParser(AppProperties properties) {
        this.webhookSecret = properties.stripe().webhookSecret();
    }

    public PaymentEvent parse(String payload, String signature) {
        if (signature == null || webhookSecret == null || webhookSecret.isBlank()) {
            throw new InvalidWebhookSignatureException();
        }

        Event event;
        try {
            event = Webhook.constructEvent(payload, signature, webhookSecret);
        } catch (SignatureVerificationException | RuntimeException e) {
            log.warn("rejected stripe webhook: {}", e.getClass().getSimpleName());
            throw new InvalidWebhookSignatureException();
        }

        var kind = switch (event.getType()) {
            case "payment_intent.succeeded" -> PaymentEvent.Kind.SUCCEEDED;
            case "payment_intent.payment_failed", "payment_intent.canceled" -> PaymentEvent.Kind.FAILED;
            default -> PaymentEvent.Kind.IGNORED;
        };
        if (kind == PaymentEvent.Kind.IGNORED) {
            return new PaymentEvent(event.getId(), event.getType(), kind, null, null, 0);
        }

        var intent = (PaymentIntent) readObject(event);
        var amount = intent.getAmountReceived() == null ? 0 : intent.getAmountReceived();
        return new PaymentEvent(event.getId(), event.getType(), kind, intent.getId(), orderId(intent), amount);
    }

    private StripeObject readObject(Event event) {
        var deserializer = event.getDataObjectDeserializer();
        return deserializer.getObject().orElseGet(() -> {
            try {
                return deserializer.deserializeUnsafe();
            } catch (EventDataObjectDeserializationException e) {
                throw new IllegalStateException("cannot read stripe event " + event.getId(), e);
            }
        });
    }

    private UUID orderId(PaymentIntent intent) {
        var value = intent.getMetadata() == null ? null : intent.getMetadata().get("orderId");
        try {
            return value == null ? null : UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
