package com.dominio.service.admin;

import com.dominio.domain.order.OrderStatus;
import com.dominio.dto.response.SummaryGetResponse;
import com.dominio.repository.order.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SummaryService {

    private static final Set<OrderStatus> SOLD = Set.of(OrderStatus.PAID, OrderStatus.DELIVERED);

    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public SummaryGetResponse summary() {
        var byStatus = new EnumMap<OrderStatus, Long>(OrderStatus.class);
        for (var status : OrderStatus.values()) {
            byStatus.put(status, 0L);
        }

        long unitsSold = 0;
        long revenue = 0;
        for (var totals : orderRepository.sumByStatus()) {
            byStatus.put(totals.getStatus(), totals.getOrders());
            if (SOLD.contains(totals.getStatus())) {
                unitsSold += totals.getQuantity();
                revenue += totals.getAmountCents();
            }
        }
        return new SummaryGetResponse(unitsSold, revenue, byStatus, byStatus.get(OrderStatus.PENDING));
    }
}
