package com.vieir4ndo.vieir4ndostore.order.controller;

import com.vieir4ndo.vieir4ndostore.order.dto.CreateOrderRequest;
import com.vieir4ndo.vieir4ndostore.order.dto.OrderResponse;
import com.vieir4ndo.vieir4ndostore.order.dto.UpdateOrderStatusRequest;
import com.vieir4ndo.vieir4ndostore.order.service.OrderService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Orders")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> create(Authentication authentication, @Valid @RequestBody CreateOrderRequest request) {
        OrderResponse response = orderService.create(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public Page<OrderResponse> findMyOrders(Authentication authentication, Pageable pageable) {
        return orderService.findByUser(authentication.getName(), pageable);
    }

    @GetMapping("/{id}")
    public OrderResponse findById(@PathVariable Long id) {
        return orderService.findById(id);
    }

    @PatchMapping("/{id}/status")
    public OrderResponse updateStatus(Authentication authentication, @PathVariable Long id,
                                       @Valid @RequestBody UpdateOrderStatusRequest request) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        return orderService.updateStatus(id, authentication.getName(), isAdmin, request.status());
    }
}


