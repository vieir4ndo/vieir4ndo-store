package com.vieir4ndo.vieir4ndostore.order.event;

import com.vieir4ndo.vieir4ndostore.notification.domain.NotificationType;
import com.vieir4ndo.vieir4ndostore.notification.service.NotificationService;
import com.vieir4ndo.vieir4ndostore.order.domain.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OrderStatusChangedListenerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private OrderStatusChangedListener listener;

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"PAID", "SHIPPED", "DELIVERED", "CANCELLED"})
    void persistsNotificationForEachTerminalStatus(OrderStatus newStatus) {
        OrderStatusChangedEvent event = new OrderStatusChangedEvent(100L, "alice", OrderStatus.PENDING, newStatus);

        listener.onOrderStatusChanged(event);

        NotificationType expectedType = switch (newStatus) {
            case PAID -> NotificationType.ORDER_PAID;
            case SHIPPED -> NotificationType.ORDER_SHIPPED;
            case DELIVERED -> NotificationType.ORDER_DELIVERED;
            case CANCELLED -> NotificationType.ORDER_CANCELLED;
            default -> throw new IllegalStateException("Unexpected status: " + newStatus);
        };

        verify(notificationService).notify(eq("alice"), eq(expectedType), anyString());
    }

    @Test
    void doesNotNotifyForPendingStatus() {
        OrderStatusChangedEvent event = new OrderStatusChangedEvent(100L, "alice", OrderStatus.CANCELLED, OrderStatus.PENDING);

        listener.onOrderStatusChanged(event);

        verify(notificationService, never()).notify(anyString(), org.mockito.ArgumentMatchers.any(), anyString());
    }
}

