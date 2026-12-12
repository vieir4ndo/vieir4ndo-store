package com.vieir4ndo.vieir4ndostore.order.command;

import com.vieir4ndo.vieir4ndostore.catalog.domain.Product;
import com.vieir4ndo.vieir4ndostore.catalog.domain.Stock;
import com.vieir4ndo.vieir4ndostore.catalog.repository.ProductRepository;
import com.vieir4ndo.vieir4ndostore.catalog.repository.StockRepository;
import com.vieir4ndo.vieir4ndostore.common.exception.BusinessException;
import com.vieir4ndo.vieir4ndostore.common.exception.ResourceNotFoundException;
import com.vieir4ndo.vieir4ndostore.order.domain.Order;
import com.vieir4ndo.vieir4ndostore.order.domain.OrderItem;
import com.vieir4ndo.vieir4ndostore.order.domain.OrderStatus;
import com.vieir4ndo.vieir4ndostore.order.event.OrderCreatedEvent;
import com.vieir4ndo.vieir4ndostore.order.repository.OrderRepository;
import com.vieir4ndo.vieir4ndostore.user.domain.User;
import com.vieir4ndo.vieir4ndostore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Handles the {@link CreateOrderCommand}: validates stock, creates the order
 * with its items, decrements stock and publishes an {@link OrderCreatedEvent}.
 */
@Component
@RequiredArgsConstructor
public class CreateOrderHandler {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final StockRepository stockRepository;
    private final OrderRepository orderRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Order handle(CreateOrderCommand command) {
        User user = userRepository.findByUsername(command.username())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + command.username()));

        Order order = Order.builder()
                .user(user)
                .status(OrderStatus.PENDING)
                .total(BigDecimal.ZERO)
                .build();

        BigDecimal total = BigDecimal.ZERO;

        for (CreateOrderCommand.Item itemCommand : command.items()) {
            Product product = productRepository.findById(itemCommand.productId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Product", itemCommand.productId()));

            Stock stock = stockRepository.findByProductId(product.getId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Stock", product.getId()));

            if (stock.getQuantity() < itemCommand.quantity()) {
                throw new BusinessException("Insufficient stock for product: " + product.getSku());
            }
            stock.decrease(itemCommand.quantity());

            OrderItem orderItem = OrderItem.builder()
                    .product(product)
                    .quantity(itemCommand.quantity())
                    .unitPrice(product.getPrice())
                    .build();
            order.addItem(orderItem);

            total = total.add(orderItem.getSubtotal());
        }

        order.setTotal(total);
        Order saved = orderRepository.save(order);

        eventPublisher.publishEvent(new OrderCreatedEvent(saved.getId(), user.getUsername(), total));

        return saved;
    }
}

