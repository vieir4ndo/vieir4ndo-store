package com.vieir4ndo.vieir4ndostore.order.command;

import com.vieir4ndo.vieir4ndostore.catalog.domain.Stock;
import com.vieir4ndo.vieir4ndostore.catalog.repository.StockRepository;
import com.vieir4ndo.vieir4ndostore.common.exception.BusinessException;
import com.vieir4ndo.vieir4ndostore.common.exception.ResourceNotFoundException;
import com.vieir4ndo.vieir4ndostore.order.domain.Order;
import com.vieir4ndo.vieir4ndostore.order.domain.OrderItem;
import com.vieir4ndo.vieir4ndostore.order.domain.OrderStatus;
import com.vieir4ndo.vieir4ndostore.order.event.OrderStatusChangedEvent;
import com.vieir4ndo.vieir4ndostore.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles the {@link UpdateOrderStatusCommand}: enforces authorization rules,
 * validates the status transition against the order lifecycle state machine,
 * restocks products when an order is cancelled and publishes an
 * {@link OrderStatusChangedEvent}.
 */
@Component
@RequiredArgsConstructor
public class UpdateOrderStatusHandler {

    private final OrderRepository orderRepository;
    private final StockRepository stockRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Order handle(UpdateOrderStatusCommand command) {
        Order order = orderRepository.findById(command.orderId())
                .orElseThrow(() -> ResourceNotFoundException.of("Order", command.orderId()));

        boolean isOwner = order.getUser().getUsername().equals(command.requesterUsername());
        if (!command.requesterIsAdmin() && !isOwner) {
            throw new AccessDeniedException("You do not have permission to update this order");
        }

        OrderStatus current = order.getStatus();
        OrderStatus target = command.newStatus();

        // Regular customers may only cancel their own orders; every other
        // transition (PAID, SHIPPED, DELIVERED) is restricted to administrators.
        if (!command.requesterIsAdmin() && target != OrderStatus.CANCELLED) {
            throw new AccessDeniedException("Only administrators can set this order status");
        }

        if (current == target) {
            throw new BusinessException("Order is already in status " + current);
        }

        if (!current.canTransitionTo(target)) {
            throw new BusinessException("Cannot transition order from " + current + " to " + target);
        }

        if (target == OrderStatus.CANCELLED) {
            restock(order);
        }

        order.setStatus(target);
        Order saved = orderRepository.save(order);

        eventPublisher.publishEvent(
                new OrderStatusChangedEvent(saved.getId(), order.getUser().getUsername(), current, target));

        return saved;
    }

    private void restock(Order order) {
        for (OrderItem item : order.getItems()) {
            stockRepository.findByProductId(item.getProduct().getId())
                    .ifPresent(stock -> increaseStock(stock, item.getQuantity()));
        }
    }

    private void increaseStock(Stock stock, int quantity) {
        stock.increase(quantity);
    }
}

