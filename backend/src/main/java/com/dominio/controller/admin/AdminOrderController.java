package com.dominio.controller.admin;

import com.dominio.config.AppProperties;
import com.dominio.domain.order.OrderStatus;
import com.dominio.dto.response.AdminOrderGetResponse;
import com.dominio.dto.response.PageResponse;
import com.dominio.mapper.OrderMapper;
import com.dominio.service.admin.AdminOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final AdminOrderService orderService;
    private final OrderMapper mapper;
    private final AppProperties properties;

    @GetMapping
    public ResponseEntity<PageResponse<AdminOrderGetResponse>> findAll(@RequestParam(required = false) OrderStatus status,
                                                                       @RequestParam(defaultValue = "0") int page) {
        var orders = orderService.findAll(status, page).map(order -> mapper.toAdminOrderGetResponse(order, properties.storeOrigin()));
        return ResponseEntity.ok(PageResponse.of(orders));
    }

    @PatchMapping("/{id}/delivered")
    public ResponseEntity<AdminOrderGetResponse> markDelivered(@PathVariable UUID id) {
        return ResponseEntity.ok(mapper.toAdminOrderGetResponse(orderService.markDelivered(id), properties.storeOrigin()));
    }
}
