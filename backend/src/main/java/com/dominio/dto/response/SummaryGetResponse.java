package com.dominio.dto.response;

import com.dominio.domain.order.OrderStatus;

import java.util.Map;

public record SummaryGetResponse(
        long unitsSold,
        long revenueCents,
        Map<OrderStatus, Long> ordersByStatus,
        long pendingOrders) {
}
