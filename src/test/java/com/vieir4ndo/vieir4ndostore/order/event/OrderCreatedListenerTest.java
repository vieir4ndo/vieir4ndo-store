package com.vieir4ndo.vieir4ndostore.order.event;

import com.vieir4ndo.vieir4ndostore.notification.domain.NotificationType;
import com.vieir4ndo.vieir4ndostore.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OrderCreatedListenerTest {

    @Mock
    private NotificationService notificationService;

    @Captor
    private ArgumentCaptor<String> messageCaptor;

    @InjectMocks
    private OrderCreatedListener listener;

    @Test
    void persistsNotificationWhenOrderIsCreated() {
        OrderCreatedEvent event = new OrderCreatedEvent(100L, "alice", BigDecimal.valueOf(50));

        listener.onOrderCreated(event);

        verify(notificationService).notify(
                org.mockito.ArgumentMatchers.eq("alice"),
                org.mockito.ArgumentMatchers.eq(NotificationType.ORDER_CREATED),
                messageCaptor.capture());

        assertThat(messageCaptor.getValue())
                .contains("#100")
                .contains("50");
    }
}

