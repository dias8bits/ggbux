package com.ggbux.service.order;

import com.ggbux.domain.order.Order;
import com.ggbux.dto.request.CheckoutPostRequest;
import com.ggbux.exception.PaymentGatewayException;
import com.ggbux.gateway.PixChargeRequest;
import com.ggbux.gateway.PixGateway;
import com.ggbux.service.security.RateLimitService;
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
