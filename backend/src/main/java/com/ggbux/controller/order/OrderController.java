package com.ggbux.controller.order;

import com.ggbux.config.ClientIpResolver;
import com.ggbux.dto.request.CheckoutPostRequest;
import com.ggbux.dto.response.CheckoutPostResponse;
import com.ggbux.dto.response.OrderGetResponse;
import com.ggbux.mapper.OrderMapper;
import com.ggbux.service.order.CheckoutService;
import com.ggbux.service.order.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class OrderController {

    private final CheckoutService checkoutService;
    private final OrderService orderService;
    private final OrderMapper mapper;

    @PostMapping("/checkout")
    public ResponseEntity<CheckoutPostResponse> checkout(@Valid @RequestBody CheckoutPostRequest request,
                                                         HttpServletRequest httpRequest) {
        var order = checkoutService.checkout(request, ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toCheckoutPostResponse(order));
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<OrderGetResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(mapper.toOrderGetResponse(orderService.findByIdOrElseThrow(id)));
    }
}
