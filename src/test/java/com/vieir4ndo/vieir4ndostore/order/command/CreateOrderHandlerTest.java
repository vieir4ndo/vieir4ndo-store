package com.vieir4ndo.vieir4ndostore.order.command;

import com.vieir4ndo.vieir4ndostore.catalog.domain.Product;
import com.vieir4ndo.vieir4ndostore.catalog.domain.Stock;
import com.vieir4ndo.vieir4ndostore.catalog.repository.ProductRepository;
import com.vieir4ndo.vieir4ndostore.catalog.repository.StockRepository;
import com.vieir4ndo.vieir4ndostore.common.exception.BusinessException;
import com.vieir4ndo.vieir4ndostore.common.exception.ResourceNotFoundException;
import com.vieir4ndo.vieir4ndostore.order.domain.Order;
import com.vieir4ndo.vieir4ndostore.order.domain.OrderStatus;
import com.vieir4ndo.vieir4ndostore.order.event.OrderCreatedEvent;
import com.vieir4ndo.vieir4ndostore.order.repository.OrderRepository;
import com.vieir4ndo.vieir4ndostore.user.domain.User;
import com.vieir4ndo.vieir4ndostore.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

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
class CreateOrderHandlerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Captor
    private ArgumentCaptor<OrderCreatedEvent> eventCaptor;

    @InjectMocks
    private CreateOrderHandler handler;

    private User user;
    private Product productA;
    private Product productB;
    private Stock stockA;
    private Stock stockB;

    @BeforeEach
    void setUp() {
        user = User.builder().username("alice").build();
        user.setId(1L);

        productA = Product.builder().sku("SKU-A").name("Widget A").price(BigDecimal.valueOf(10)).build();
        productA.setId(10L);
        productB = Product.builder().sku("SKU-B").name("Widget B").price(BigDecimal.valueOf(5)).build();
        productB.setId(20L);

        stockA = Stock.builder().product(productA).quantity(10).build();
        stockB = Stock.builder().product(productB).quantity(3).build();
    }

    @Test
    void createsOrderWithMultipleItemsAndDecreasesStock() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(productRepository.findById(10L)).thenReturn(Optional.of(productA));
        when(productRepository.findById(20L)).thenReturn(Optional.of(productB));
        when(stockRepository.findByProductId(10L)).thenReturn(Optional.of(stockA));
        when(stockRepository.findByProductId(20L)).thenReturn(Optional.of(stockB));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(100L);
            return o;
        });

        CreateOrderCommand command = new CreateOrderCommand("alice", List.of(
                new CreateOrderCommand.Item(10L, 2),
                new CreateOrderCommand.Item(20L, 3)
        ));

        Order order = handler.handle(command);

        assertThat(order.getId()).isEqualTo(100L);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getItems()).hasSize(2);
        // 2 * 10 + 3 * 5 = 35
        assertThat(order.getTotal()).isEqualByComparingTo(BigDecimal.valueOf(35));
        assertThat(stockA.getQuantity()).isEqualTo(8);
        assertThat(stockB.getQuantity()).isEqualTo(0);

        verify(eventPublisher).publishEvent(eventCaptor.capture());
        OrderCreatedEvent event = eventCaptor.getValue();
        assertThat(event.orderId()).isEqualTo(100L);
        assertThat(event.username()).isEqualTo("alice");
        assertThat(event.total()).isEqualByComparingTo(BigDecimal.valueOf(35));
    }

    @Test
    void throwsWhenUserNotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        CreateOrderCommand command = new CreateOrderCommand("ghost", List.of(new CreateOrderCommand.Item(10L, 1)));

        assertThatThrownBy(() -> handler.handle(command))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(orderRepository, never()).save(any());
    }

    @Test
    void throwsWhenProductNotFound() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        CreateOrderCommand command = new CreateOrderCommand("alice", List.of(new CreateOrderCommand.Item(99L, 1)));

        assertThatThrownBy(() -> handler.handle(command))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(orderRepository, never()).save(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void throwsWhenStockRecordMissing() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(productRepository.findById(10L)).thenReturn(Optional.of(productA));
        when(stockRepository.findByProductId(10L)).thenReturn(Optional.empty());

        CreateOrderCommand command = new CreateOrderCommand("alice", List.of(new CreateOrderCommand.Item(10L, 1)));

        assertThatThrownBy(() -> handler.handle(command))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void throwsWhenInsufficientStock() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(productRepository.findById(20L)).thenReturn(Optional.of(productB));
        when(stockRepository.findByProductId(20L)).thenReturn(Optional.of(stockB));

        CreateOrderCommand command = new CreateOrderCommand("alice", List.of(new CreateOrderCommand.Item(20L, 10)));

        assertThatThrownBy(() -> handler.handle(command))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Insufficient stock");

        assertThat(stockB.getQuantity()).isEqualTo(3); // unchanged
        verify(orderRepository, never()).save(any());
        verify(eventPublisher, never()).publishEvent(any());
    }
}


