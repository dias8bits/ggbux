package com.dominio.service.order;

import com.dominio.config.AppProperties;
import com.dominio.domain.order.Order;
import com.dominio.domain.order.OrderStatus;
import com.dominio.domain.store.StoreSettings;
import com.dominio.dto.request.CheckoutPostRequest;
import com.dominio.exception.InsufficientStockException;
import com.dominio.exception.InvalidQuantityException;
import com.dominio.exception.NotFoundException;
import com.dominio.exception.OrderLimitException;
import com.dominio.exception.StoreClosedException;
import com.dominio.gateway.PixCharge;
import com.dominio.repository.order.OrderRepository;
import com.dominio.repository.store.StoreSettingsRepository;
import com.dominio.util.LogMasker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final StoreSettingsRepository settingsRepository;
    private final AppProperties properties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Order findByIdOrElseThrow(UUID id) {
        return orderRepository.findById(id).orElseThrow(() -> new NotFoundException("pedido não encontrado"));
    }

    @Transactional
    public Order reserve(CheckoutPostRequest request, String clientIp) {
        var settings = settingsRepository.lock();
        if (!settings.isOpen()) {
            throw new StoreClosedException(settings.getClosedMessage());
        }

        int quantity = request.quantity();
        if (quantity < settings.getMinQuantity() || quantity > settings.getMaxQuantity()) {
            throw new InvalidQuantityException(settings.getMinQuantity(), settings.getMaxQuantity());
        }
        if (settings.getStock() < quantity) {
            throw new InsufficientStockException(settings.getStock());
        }

        var email = request.email().trim().toLowerCase(Locale.ROOT);
        var limits = properties.limits();
        if (orderRepository.countByStatusAndEmail(OrderStatus.PENDING, email) >= limits.pendingPerEmail()) {
            throw new OrderLimitException("já existe um pedido aguardando pagamento para este e-mail");
        }
        if (clientIp != null && orderRepository.countByStatusAndClientIp(OrderStatus.PENDING, clientIp) >= limits.pendingPerIp()) {
            throw new OrderLimitException("muitos pedidos aguardando pagamento, pague ou aguarde expirar");
        }

        settings.reserve(quantity);
        var now = clock.instant();
        var order = Order.builder()
                .id(UUID.randomUUID())
                .quantity(quantity)
                .amountCents(Math.multiplyExact((long) quantity, settings.getPriceCentsPerUnit()))
                .email(email)
                .discord(request.discord().trim())
                .gameNick(request.gameNick().trim())
                .status(OrderStatus.PENDING)
                .clientIp(clientIp)
                .createdAt(now)
                .expiresAt(now.plus(properties.payment().pixExpiresAfter()))
                .build();
        log.info("order {} reserved {} units for {}", order.getId(), quantity, LogMasker.email(email));
        return orderRepository.save(order);
    }

    @Transactional
    public Order attachPix(UUID orderId, PixCharge charge) {
        var order = findByIdOrElseThrow(orderId);
        order.setStripePaymentIntentId(charge.paymentIntentId());
        order.setPixCopyPaste(charge.copyPaste());
        order.setPixQrImageUrl(charge.qrImageUrl());
        order.setPixHostedInstructionsUrl(charge.hostedInstructionsUrl());
        if (charge.expiresAt() != null) {
            order.setExpiresAt(charge.expiresAt());
        }
        return order;
    }

    @Transactional
    public void releaseReservation(UUID orderId) {
        var settings = settingsRepository.lock();
        orderRepository.findById(orderId)
                .filter(order -> order.getStatus() == OrderStatus.PENDING)
                .ifPresent(order -> expire(order, settings));
    }

    @Transactional
    public void confirmPayment(UUID orderId, String paymentIntentId, long amountReceived) {
        var settings = settingsRepository.lock();
        var found = find(orderId, paymentIntentId);
        if (found.isEmpty()) {
            log.warn("payment {} received for unknown order", paymentIntentId);
            return;
        }

        var order = found.get();
        switch (order.getStatus()) {
            case PENDING -> {
                if (amountReceived != order.getAmountCents()) {
                    log.error("order {} paid {} but expected {}", order.getId(), amountReceived, order.getAmountCents());
                    settings.release(order.getQuantity());
                    order.setStatus(OrderStatus.NEEDS_REFUND);
                    return;
                }
                markPaid(order);
            }
            case EXPIRED -> {
                if (amountReceived == order.getAmountCents() && settings.getStock() >= order.getQuantity()) {
                    settings.reserve(order.getQuantity());
                    markPaid(order);
                    log.info("order {} paid after expiration, stock reserved again", order.getId());
                } else {
                    order.setStatus(OrderStatus.NEEDS_REFUND);
                    log.warn("order {} paid after expiration without stock, needs refund", order.getId());
                }
            }
            default -> log.debug("order {} already {}, ignoring payment", order.getId(), order.getStatus());
        }
    }

    @Transactional
    public void failPayment(UUID orderId, String paymentIntentId) {
        var settings = settingsRepository.lock();
        find(orderId, paymentIntentId)
                .filter(order -> order.getStatus() == OrderStatus.PENDING)
                .ifPresent(order -> expire(order, settings));
    }

    @Transactional
    public int expireOverdue() {
        var settings = settingsRepository.lock();
        var limit = clock.instant().minus(properties.expiration().grace());
        var overdue = orderRepository.findByStatusAndExpiresAtBefore(OrderStatus.PENDING, limit);
        overdue.forEach(order -> expire(order, settings));
        return overdue.size();
    }

    private Optional<Order> find(UUID orderId, String paymentIntentId) {
        var byId = orderId == null ? Optional.<Order>empty() : orderRepository.findById(orderId);
        return byId.isPresent() || paymentIntentId == null ? byId : orderRepository.findByStripePaymentIntentId(paymentIntentId);
    }

    private void markPaid(Order order) {
        order.setStatus(OrderStatus.PAID);
        order.setPaidAt(clock.instant());
        log.info("order {} paid", order.getId());
    }

    private void expire(Order order, StoreSettings settings) {
        settings.release(order.getQuantity());
        order.setStatus(OrderStatus.EXPIRED);
        log.info("order {} expired, {} units returned to stock", order.getId(), order.getQuantity());
    }
}
