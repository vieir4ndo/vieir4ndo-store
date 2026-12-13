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
import com.vieir4ndo.vieir4ndostore.catalog.domain.Product;
import com.vieir4ndo.vieir4ndostore.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CreateOrderHandler createOrderHandler;

    @Mock
    private UpdateOrderStatusHandler updateOrderStatusHandler;

    @Captor
    private ArgumentCaptor<CreateOrderCommand> createCommandCaptor;

    @Captor
    private ArgumentCaptor<UpdateOrderStatusCommand> updateCommandCaptor;

    @InjectMocks
    private OrderService orderService;

    private Order order;

    @BeforeEach
    void setUp() {
        User user = User.builder().username("alice").build();
        user.setId(1L);

        Product product = Product.builder().sku("SKU-1").name("Widget").price(BigDecimal.TEN).build();
        product.setId(10L);

        OrderItem item = OrderItem.builder().product(product).quantity(2).unitPrice(BigDecimal.TEN).build();

        order = Order.builder()
                .user(user)
                .status(OrderStatus.PENDING)
                .total(BigDecimal.valueOf(20))
                .items(List.of(item))
                .build();
        order.setId(100L);
    }

    @Test
    void createDelegatesToHandlerAndMapsResponse() {
        CreateOrderRequest request = new CreateOrderRequest(List.of(new CreateOrderRequest.Item(10L, 2)));
        when(createOrderHandler.handle(any(CreateOrderCommand.class))).thenReturn(order);

        OrderResponse response = orderService.create("alice", request);

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.status()).isEqualTo("PENDING");
        assertThat(response.total()).isEqualByComparingTo(BigDecimal.valueOf(20));
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).productId()).isEqualTo(10L);
        assertThat(response.items().get(0).subtotal()).isEqualByComparingTo(BigDecimal.valueOf(20));

        org.mockito.Mockito.verify(createOrderHandler).handle(createCommandCaptor.capture());
        CreateOrderCommand command = createCommandCaptor.getValue();
        assertThat(command.username()).isEqualTo("alice");
        assertThat(command.items()).hasSize(1);
        assertThat(command.items().get(0).productId()).isEqualTo(10L);
        assertThat(command.items().get(0).quantity()).isEqualTo(2);
    }

    @Test
    void updateStatusDelegatesToHandlerAndMapsResponse() {
        order.setStatus(OrderStatus.PAID);
        when(updateOrderStatusHandler.handle(any(UpdateOrderStatusCommand.class))).thenReturn(order);

        OrderResponse response = orderService.updateStatus(100L, "admin", true, OrderStatus.PAID);

        assertThat(response.status()).isEqualTo("PAID");

        org.mockito.Mockito.verify(updateOrderStatusHandler).handle(updateCommandCaptor.capture());
        UpdateOrderStatusCommand command = updateCommandCaptor.getValue();
        assertThat(command.orderId()).isEqualTo(100L);
        assertThat(command.requesterUsername()).isEqualTo("admin");
        assertThat(command.requesterIsAdmin()).isTrue();
        assertThat(command.newStatus()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    void findByUserMapsPagedResults() {
        Pageable pageable = Pageable.ofSize(10);
        when(orderRepository.findByUserUsername("alice", pageable))
                .thenReturn(new PageImpl<>(List.of(order), pageable, 1));

        Page<OrderResponse> result = orderService.findByUser("alice", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).id()).isEqualTo(100L);
    }

    @Test
    void findByIdReturnsOrder() {
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        OrderResponse response = orderService.findById(100L);

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.status()).isEqualTo("PENDING");
    }

    @Test
    void findByIdThrowsWhenNotFound() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.findById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

