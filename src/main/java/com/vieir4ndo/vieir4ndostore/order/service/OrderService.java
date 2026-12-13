package com.vieir4ndo.vieir4ndostore.order.service;

import com.vieir4ndo.vieir4ndostore.common.exception.ResourceNotFoundException;
import com.vieir4ndo.vieir4ndostore.order.command.CreateOrderCommand;
import com.vieir4ndo.vieir4ndostore.order.command.CreateOrderHandler;
import com.vieir4ndo.vieir4ndostore.order.command.UpdateOrderStatusCommand;
import com.vieir4ndo.vieir4ndostore.order.command.UpdateOrderStatusHandler;
import com.vieir4ndo.vieir4ndostore.order.domain.Order;
import com.vieir4ndo.vieir4ndostore.order.domain.OrderItem;
import com.vieir4ndo.vieir4ndostore.order.domain.OrderStatus;
import com.vieir4ndo.vieir4ndostore.order.dto.CreateOrderRequest;
import com.vieir4ndo.vieir4ndostore.order.dto.OrderResponse;
import com.vieir4ndo.vieir4ndostore.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final CreateOrderHandler createOrderHandler;
    private final UpdateOrderStatusHandler updateOrderStatusHandler;

    public OrderResponse create(String username, CreateOrderRequest request) {
        List<CreateOrderCommand.Item> items = request.items().stream()
                .map(i -> new CreateOrderCommand.Item(i.productId(), i.quantity()))
                .toList();
        Order order = createOrderHandler.handle(new CreateOrderCommand(username, items));
        return toResponse(order);
    }

    public OrderResponse updateStatus(Long orderId, String requesterUsername, boolean requesterIsAdmin, OrderStatus newStatus) {
        Order order = updateOrderStatusHandler.handle(
                new UpdateOrderStatusCommand(orderId, requesterUsername, requesterIsAdmin, newStatus));
        return toResponse(order);
    }


    @Transactional(readOnly = true)
    public Page<OrderResponse> findByUser(String username, Pageable pageable) {
        return orderRepository.findByUserUsername(username, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id) {
        return toResponse(orderRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Order", id)));
    }

    private OrderResponse toResponse(Order order) {
        List<OrderResponse.OrderItemResponse> items = order.getItems().stream()
                .map(this::toItemResponse)
                .toList();
        return new OrderResponse(
                order.getId(),
                order.getStatus().name(),
                order.getTotal(),
                order.getCreatedAt(),
                items
        );
    }

    private OrderResponse.OrderItemResponse toItemResponse(OrderItem item) {
        return new OrderResponse.OrderItemResponse(
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getSubtotal()
        );
    }
}


