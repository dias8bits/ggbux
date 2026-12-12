package com.dominio.service.order;

import com.dominio.domain.order.Order;
import com.dominio.dto.request.CheckoutPostRequest;
import com.dominio.exception.PaymentGatewayException;
import com.dominio.gateway.PixChargeRequest;
import com.dominio.gateway.PixGateway;
import com.dominio.service.security.RateLimitService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final OrderService orderService;
    private final PixGateway pixGateway;
    private final RateLimitService rateLimitService;

    public Order checkout(CheckoutPostRequest request, String clientIp) {
        rateLimitService.checkCheckout(clientIp);

        var order = orderService.reserve(request, clientIp);
        try {
            var charge = pixGateway.createCharge(new PixChargeRequest(
                    order.getId(), order.getAmountCents(), order.getEmail(), String.valueOf(order.getQuantity())));
            return orderService.attachPix(order.getId(), charge);
        } catch (RuntimeException e) {
            log.error("pix creation failed for order {}, releasing stock", order.getId());
            orderService.releaseReservation(order.getId());
            throw e instanceof PaymentGatewayException gatewayException ? gatewayException : new PaymentGatewayException();
        }
    }
}
