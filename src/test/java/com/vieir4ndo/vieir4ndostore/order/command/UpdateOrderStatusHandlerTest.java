package com.vieir4ndo.vieir4ndostore.order.command;

import com.vieir4ndo.vieir4ndostore.catalog.domain.Product;
import com.vieir4ndo.vieir4ndostore.catalog.domain.Stock;
import com.vieir4ndo.vieir4ndostore.catalog.repository.StockRepository;
import com.vieir4ndo.vieir4ndostore.common.exception.BusinessException;
import com.vieir4ndo.vieir4ndostore.common.exception.ResourceNotFoundException;
import com.vieir4ndo.vieir4ndostore.order.domain.Order;
import com.vieir4ndo.vieir4ndostore.order.domain.OrderItem;
import com.vieir4ndo.vieir4ndostore.order.domain.OrderStatus;
import com.vieir4ndo.vieir4ndostore.order.event.OrderStatusChangedEvent;
import com.vieir4ndo.vieir4ndostore.order.repository.OrderRepository;
import com.vieir4ndo.vieir4ndostore.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateOrderStatusHandlerTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Captor
    private ArgumentCaptor<OrderStatusChangedEvent> eventCaptor;

    @InjectMocks
    private UpdateOrderStatusHandler handler;

    private User owner;
    private Order order;
    private Product product;
    private Stock stock;

    @BeforeEach
    void setUp() {
        owner = User.builder().username("alice").build();
        owner.setId(1L);

        product = Product.builder().sku("SKU-1").name("Widget").price(BigDecimal.TEN).build();
        product.setId(10L);

        stock = Stock.builder().product(product).quantity(5).build();

        OrderItem item = OrderItem.builder().product(product).quantity(2).unitPrice(BigDecimal.TEN).build();

        order = Order.builder()
                .user(owner)
                .status(OrderStatus.PENDING)
                .total(BigDecimal.valueOf(20))
                .items(new java.util.ArrayList<>(List.of(item)))
                .build();
        order.setId(100L);
        item.setOrder(order);
    }

    @Test
    void adminCanTransitionPendingToPaid() {
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order result = handler.handle(new UpdateOrderStatusCommand(100L, "admin", true, OrderStatus.PAID));

        assertThat(result.getStatus()).isEqualTo(OrderStatus.PAID);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        OrderStatusChangedEvent event = eventCaptor.getValue();
        assertThat(event.orderId()).isEqualTo(100L);
        assertThat(event.username()).isEqualTo("alice");
        assertThat(event.previousStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(event.newStatus()).isEqualTo(OrderStatus.PAID);
        verify(stockRepository, never()).findByProductId(any());
    }

    @Test
    void ownerCanCancelOwnPendingOrderAndStockIsRestocked() {
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(stockRepository.findByProductId(10L)).thenReturn(Optional.of(stock));

        Order result = handler.handle(new UpdateOrderStatusCommand(100L, "alice", false, OrderStatus.CANCELLED));

        assertThat(result.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(stock.getQuantity()).isEqualTo(7); // 5 + 2 restocked
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().newStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void nonOwnerNonAdminCannotUpdateOrder() {
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        UpdateOrderStatusCommand command = new UpdateOrderStatusCommand(100L, "bob", false, OrderStatus.CANCELLED);

        assertThatThrownBy(() -> handler.handle(command))
                .isInstanceOf(AccessDeniedException.class);

        verify(orderRepository, never()).save(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void ownerCannotPerformAdminOnlyTransition() {
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        UpdateOrderStatusCommand command = new UpdateOrderStatusCommand(100L, "alice", false, OrderStatus.PAID);

        assertThatThrownBy(() -> handler.handle(command))
                .isInstanceOf(AccessDeniedException.class);

        verify(orderRepository, never()).save(any());
    }

    @Test
    void invalidTransitionThrowsBusinessException() {
        order.setStatus(OrderStatus.DELIVERED);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        UpdateOrderStatusCommand command = new UpdateOrderStatusCommand(100L, "admin", true, OrderStatus.PENDING);

        assertThatThrownBy(() -> handler.handle(command))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Cannot transition");

        verify(orderRepository, never()).save(any());
    }

    @Test
    void settingSameStatusThrowsBusinessException() {
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        UpdateOrderStatusCommand command = new UpdateOrderStatusCommand(100L, "admin", true, OrderStatus.PENDING);

        assertThatThrownBy(() -> handler.handle(command))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already in status");
    }

    @Test
    void orderNotFoundThrowsResourceNotFoundException() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());
        UpdateOrderStatusCommand command = new UpdateOrderStatusCommand(999L, "admin", true, OrderStatus.PAID);

        assertThatThrownBy(() -> handler.handle(command))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}



