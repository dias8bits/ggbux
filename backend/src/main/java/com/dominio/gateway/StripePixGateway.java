package com.dominio.gateway;

import com.dominio.config.AppProperties;
import com.dominio.exception.PaymentGatewayException;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.net.RequestOptions;
import com.stripe.param.PaymentIntentCreateParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.payment", name = "gateway", havingValue = "stripe", matchIfMissing = true)
public class StripePixGateway implements PixGateway {

    private final StripeClient client;
    private final long expiresAfterSeconds;

    public StripePixGateway(AppProperties properties) {
        this.client = new StripeClient(properties.stripe().secretKey());
        this.expiresAfterSeconds = properties.payment().pixExpiresAfter().toSeconds();
    }

    @Override
    public PixCharge createCharge(PixChargeRequest request) {
        var params = PaymentIntentCreateParams.builder()
                .setAmount(request.amountCents())
                .setCurrency("brl")
                .addAllowedPaymentMethodType(PaymentIntentCreateParams.AllowedPaymentMethodType.PIX)
                .setConfirm(true)
                .setPaymentMethodData(PaymentIntentCreateParams.PaymentMethodData.builder()
                        .setType(PaymentIntentCreateParams.PaymentMethodData.Type.PIX)
                        .setBillingDetails(PaymentIntentCreateParams.PaymentMethodData.BillingDetails.builder()
                                .setEmail(request.email())
                                .build())
                        .build())
                .setPaymentMethodOptions(PaymentIntentCreateParams.PaymentMethodOptions.builder()
                        .setPix(PaymentIntentCreateParams.PaymentMethodOptions.Pix.builder()
                                .setExpiresAfterSeconds(expiresAfterSeconds)
                                .build())
                        .build())
                .setReceiptEmail(request.email())
                .setDescription(request.description())
                .putMetadata("orderId", request.orderId().toString())
                .build();
        var options = RequestOptions.builder()
                .setIdempotencyKey(request.orderId().toString())
                .build();

        try {
            var intent = client.v1().paymentIntents().create(params, options);
            PaymentIntent.NextAction.PixDisplayQrCode qr = intent.getNextAction() == null ? null : intent.getNextAction().getPixDisplayQrCode();
            if (qr == null) {
                log.error("payment intent {} has no pix qr code, status {}", intent.getId(), intent.getStatus());
                throw new PaymentGatewayException();
            }
            Instant expiresAt = qr.getExpiresAt() == null ? null : Instant.ofEpochSecond(qr.getExpiresAt());
            return new PixCharge(intent.getId(), qr.getData(), qr.getImageUrlPng(), qr.getHostedInstructionsUrl(), expiresAt);
        } catch (StripeException e) {
            log.error("stripe create payment intent failed for order {}: {} ({})",
                    request.orderId(), e.getCode(), e.getStatusCode());
            throw new PaymentGatewayException();
        }
    }

    @Override
    public PaymentStatus retrieveStatus(String paymentIntentId) {
        try {
            return toStatus(client.v1().paymentIntents().retrieve(paymentIntentId));
        } catch (StripeException e) {
            log.error("stripe retrieve payment intent {} failed: {} ({})", paymentIntentId, e.getCode(), e.getStatusCode());
            throw new PaymentGatewayException();
        }
    }

    private PaymentStatus toStatus(PaymentIntent intent) {
        return switch (intent.getStatus()) {
            case "succeeded" -> new PaymentStatus(PaymentStatus.State.SUCCEEDED, intent.getAmountReceived());
            case "canceled", "requires_payment_method" -> new PaymentStatus(PaymentStatus.State.FAILED, 0);
            default -> PaymentStatus.pending();
        };
    }
}
