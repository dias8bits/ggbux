package com.ggbux.service.admin;

import com.ggbux.domain.order.Order;
import com.ggbux.domain.order.OrderStatus;
import com.ggbux.exception.BusinessException;
import com.ggbux.exception.NotFoundException;
import com.ggbux.repository.order.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminOrderService {

    private static final int PAGE_SIZE = 20;

    private final OrderRepository orderRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Page<Order> findAll(OrderStatus status, int page) {
        var pageable = PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by(Sort.Direction.DESC, "createdAt"));
        return status == null ? orderRepository.findAll(pageable) : orderRepository.findByStatus(status, pageable);
    }

    @Transactional
    public Order markDelivered(UUID id) {
        var order = orderRepository.findById(id).orElseThrow(() -> new NotFoundException("pedido não encontrado"));
        if (order.getStatus() != OrderStatus.PAID) {
            throw new BusinessException("só pedidos pagos podem ser marcados como entregues");
        }
        order.setStatus(OrderStatus.DELIVERED);
        order.setDeliveredAt(clock.instant());
        log.info("order {} delivered", order.getId());
        return order;
    }
}
