package com.dominio.repository.order;

import com.dominio.domain.order.Order;
import com.dominio.domain.order.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    Optional<Order> findByStripePaymentIntentId(String stripePaymentIntentId);

    long countByStatusAndEmail(OrderStatus status, String email);

    long countByStatusAndClientIp(OrderStatus status, String clientIp);

    long countByStatus(OrderStatus status);

    List<Order> findByStatus(OrderStatus status);

    List<Order> findByStatusAndExpiresAtBefore(OrderStatus status, Instant instant);

    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    @Query("""
            select o.status as status, count(o) as orders,
                   coalesce(sum(o.quantity), 0) as quantity, coalesce(sum(o.amountCents), 0) as amountCents
            from Order o
            group by o.status
            """)
    List<StatusTotals> sumByStatus();

    interface StatusTotals {
        OrderStatus getStatus();

        long getOrders();

        long getQuantity();

        long getAmountCents();
    }
}
