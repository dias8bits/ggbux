package com.ggbux.dto.response;

import com.ggbux.domain.order.OrderStatus;

import java.util.Map;

public record SummaryGetResponse(
        long unitsSold,
        long revenueCents,
        Map<OrderStatus, Long> ordersByStatus,
        long pendingOrders) {
}
