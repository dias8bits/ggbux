package com.dominio.service.order;

import com.dominio.config.AppProperties;
import com.dominio.domain.order.Order;
import com.dominio.domain.order.OrderStatus;
import com.dominio.domain.store.StoreSettings;
import com.dominio.dto.request.CheckoutPostRequest;
import com.dominio.exception.InsufficientStockException;
import com.dominio.exception.InvalidQuantityException;
import com.dominio.exception.OrderLimitException;
import com.dominio.exception.StoreClosedException;
import com.dominio.repository.order.OrderRepository;
import com.dominio.repository.store.StoreSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-12T12:00:00Z");

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private StoreSettingsRepository settingsRepository;

    private OrderService orderService;
    private StoreSettings settings;

    @BeforeEach
    void setUp() {
        var properties = new AppProperties("http://localhost:4200",
                new AppProperties.Admin("admin", "hash"),
                new AppProperties.Jwt("x".repeat(32), Duration.ofHours(1)),
                new AppProperties.Payment("fake", Duration.ofMinutes(15)),
                new AppProperties.Stripe(null, null),
                new AppProperties.Limits(1, 3),
                new AppProperties.Expiration(Duration.ofSeconds(60), Duration.ofSeconds(60)));
        orderService = new OrderService(orderRepository, settingsRepository, properties, Clock.fixed(NOW, ZoneOffset.UTC));
        settings = StoreSettings.builder().id((short) 1).open(true).stock(100).priceCentsPerThousand(50_000)
                .minQuantity(10).closedMessage("fechado").build();
    }

    @Test
    void reserve_createsPendingOrderAndDecrementsStock() {
        when(settingsRepository.lock()).thenReturn(settings);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var order = orderService.reserve(request(20, " Buyer@Mail.com "), "1.1.1.1");

        assertThat(settings.getStock()).isEqualTo(80);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getAmountCents()).isEqualTo(1000);
        assertThat(order.getEmail()).isEqualTo("buyer@mail.com");
        assertThat(order.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
    }

    @Test
    void reserve_roundsPricePerThousandUp() {
        settings.setPriceCentsPerThousand(3200);
        settings.setStock(2000);
        when(settingsRepository.lock()).thenReturn(settings);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(orderService.reserve(request(500, "a@b.com"), "1.1.1.1").getAmountCents()).isEqualTo(1600);
        assertThat(orderService.reserve(request(501, "b@b.com"), "1.1.1.1").getAmountCents()).isEqualTo(1604);
    }

    @Test
    void reserve_throwsWhenStoreIsClosed() {
        settings.setOpen(false);
        when(settingsRepository.lock()).thenReturn(settings);

        assertThatThrownBy(() -> orderService.reserve(request(20, "a@b.com"), "1.1.1.1"))
                .isInstanceOf(StoreClosedException.class)
                .hasMessage("fechado");
    }

    @Test
    void reserve_throwsWhenQuantityBelowMinimum() {
        when(settingsRepository.lock()).thenReturn(settings);

        assertThatThrownBy(() -> orderService.reserve(request(5, "a@b.com"), "1.1.1.1"))
                .isInstanceOf(InvalidQuantityException.class);
    }

    @Test
    void reserve_throwsWhenStockIsInsufficient() {
        settings.setStock(15);
        when(settingsRepository.lock()).thenReturn(settings);

        assertThatThrownBy(() -> orderService.reserve(request(20, "a@b.com"), "1.1.1.1"))
                .isInstanceOf(InsufficientStockException.class);
        assertThat(settings.getStock()).isEqualTo(15);
    }

    @Test
    void reserve_throwsWhenEmailAlreadyHasPendingOrder() {
        when(settingsRepository.lock()).thenReturn(settings);
        when(orderRepository.countByStatusAndEmail(OrderStatus.PENDING, "a@b.com")).thenReturn(1L);

        assertThatThrownBy(() -> orderService.reserve(request(20, "a@b.com"), "1.1.1.1"))
                .isInstanceOf(OrderLimitException.class);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void reserve_throwsWhenIpHasTooManyPendingOrders() {
        when(settingsRepository.lock()).thenReturn(settings);
        when(orderRepository.countByStatusAndClientIp(OrderStatus.PENDING, "1.1.1.1")).thenReturn(3L);

        assertThatThrownBy(() -> orderService.reserve(request(20, "a@b.com"), "1.1.1.1"))
                .isInstanceOf(OrderLimitException.class);
        assertThat(settings.getStock()).isEqualTo(100);
    }

    @Test
    void confirmPayment_marksPendingOrderAsPaid() {
        var order = order(OrderStatus.PENDING, 20);
        when(settingsRepository.lock()).thenReturn(settings);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        orderService.confirmPayment(order.getId(), "pi_1", 1000);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(order.getPaidAt()).isEqualTo(NOW);
        assertThat(settings.getStock()).isEqualTo(100);
    }

    @Test
    void confirmPayment_marksNeedsRefundWhenAmountDiffers() {
        var order = order(OrderStatus.PENDING, 20);
        when(settingsRepository.lock()).thenReturn(settings);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        orderService.confirmPayment(order.getId(), "pi_1", 999);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.NEEDS_REFUND);
        assertThat(settings.getStock()).isEqualTo(120);
    }

    @Test
    void confirmPayment_reservesStockAgainForExpiredOrder() {
        var order = order(OrderStatus.EXPIRED, 20);
        when(settingsRepository.lock()).thenReturn(settings);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        orderService.confirmPayment(order.getId(), "pi_1", 1000);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(settings.getStock()).isEqualTo(80);
    }

    @Test
    void confirmPayment_marksNeedsRefundForExpiredOrderWithoutStock() {
        settings.setStock(10);
        var order = order(OrderStatus.EXPIRED, 20);
        when(settingsRepository.lock()).thenReturn(settings);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        orderService.confirmPayment(order.getId(), "pi_1", 1000);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.NEEDS_REFUND);
        assertThat(settings.getStock()).isEqualTo(10);
    }

    @Test
    void confirmPayment_ignoresAlreadyPaidOrder() {
        var order = order(OrderStatus.DELIVERED, 20);
        when(settingsRepository.lock()).thenReturn(settings);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        orderService.confirmPayment(order.getId(), "pi_1", 1000);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(settings.getStock()).isEqualTo(100);
    }

    @Test
    void failPayment_expiresPendingOrderAndReturnsStock() {
        var order = order(OrderStatus.PENDING, 20);
        when(settingsRepository.lock()).thenReturn(settings);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        orderService.failPayment(order.getId(), "pi_1");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.EXPIRED);
        assertThat(settings.getStock()).isEqualTo(120);
    }

    @Test
    void expireOverdue_expiresOrdersPastGracePeriod() {
        var order = order(OrderStatus.PENDING, 20);
        when(settingsRepository.lock()).thenReturn(settings);
        when(orderRepository.findByStatusAndExpiresAtBefore(OrderStatus.PENDING, NOW.minusSeconds(60)))
                .thenReturn(List.of(order));

        var expired = orderService.expireOverdue();

        assertThat(expired).isEqualTo(1);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.EXPIRED);
        assertThat(settings.getStock()).isEqualTo(120);
    }

    private CheckoutPostRequest request(int quantity, String email) {
        return new CheckoutPostRequest(quantity, email, "buyer_1", "Buyer");
    }

    private Order order(OrderStatus status, int quantity) {
        return Order.builder().id(UUID.randomUUID()).status(status).quantity(quantity).amountCents(quantity * 50L)
                .email("a@b.com").stripePaymentIntentId("pi_1").build();
    }
}
