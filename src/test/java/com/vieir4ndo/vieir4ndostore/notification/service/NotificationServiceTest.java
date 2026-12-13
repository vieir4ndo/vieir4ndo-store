package com.vieir4ndo.vieir4ndostore.notification.service;

import com.vieir4ndo.vieir4ndostore.common.exception.ResourceNotFoundException;
import com.vieir4ndo.vieir4ndostore.notification.domain.Notification;
import com.vieir4ndo.vieir4ndostore.notification.domain.NotificationType;
import com.vieir4ndo.vieir4ndostore.notification.dto.NotificationResponse;
import com.vieir4ndo.vieir4ndostore.notification.repository.NotificationRepository;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private UserRepository userRepository;

    @Captor
    private ArgumentCaptor<Notification> notificationCaptor;

    @InjectMocks
    private NotificationService notificationService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().username("alice").build();
        user.setId(1L);
    }

    @Test
    void notifyPersistsNotificationForExistingUser() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.notify("alice", NotificationType.ORDER_CREATED, "Your order #1 was created");

        verify(notificationRepository).save(notificationCaptor.capture());
        Notification saved = notificationCaptor.getValue();
        assertThat(saved.getUser()).isEqualTo(user);
        assertThat(saved.getType()).isEqualTo(NotificationType.ORDER_CREATED);
        assertThat(saved.getMessage()).isEqualTo("Your order #1 was created");
        assertThat(saved.isRead()).isFalse();
    }

    @Test
    void notifyThrowsWhenUserNotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.notify("ghost", NotificationType.ORDER_CREATED, "message"))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void findByUserMapsEntitiesToResponses() {
        Notification notification = Notification.builder()
                .user(user)
                .type(NotificationType.ORDER_PAID)
                .message("Payment confirmed")
                .read(false)
                .build();
        notification.setId(5L);

        Pageable pageable = Pageable.ofSize(10);
        when(notificationRepository.findByUserUsernameOrderByCreatedAtDesc(eq("alice"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(notification), pageable, 1));

        Page<NotificationResponse> result = notificationService.findByUser("alice", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        NotificationResponse response = result.getContent().get(0);
        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.type()).isEqualTo(NotificationType.ORDER_PAID);
        assertThat(response.message()).isEqualTo("Payment confirmed");
        assertThat(response.read()).isFalse();
    }

    @Test
    void countUnreadDelegatesToRepository() {
        when(notificationRepository.countByUserUsernameAndReadFalse("alice")).thenReturn(3L);

        long count = notificationService.countUnread("alice");

        assertThat(count).isEqualTo(3L);
    }

    @Test
    void markAsReadSucceedsForOwner() {
        Notification notification = Notification.builder()
                .user(user)
                .type(NotificationType.ORDER_SHIPPED)
                .message("Shipped")
                .read(false)
                .build();
        notification.setId(7L);

        when(notificationRepository.findById(7L)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.markAsRead(7L, "alice");

        assertThat(notification.isRead()).isTrue();
        verify(notificationRepository).save(notification);
    }

    @Test
    void markAsReadThrowsForNonOwner() {
        Notification notification = Notification.builder()
                .user(user)
                .type(NotificationType.ORDER_SHIPPED)
                .message("Shipped")
                .read(false)
                .build();
        notification.setId(7L);

        when(notificationRepository.findById(7L)).thenReturn(Optional.of(notification));

        assertThatThrownBy(() -> notificationService.markAsRead(7L, "bob"))
                .isInstanceOf(AccessDeniedException.class);

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void markAsReadThrowsWhenNotificationNotFound() {
        when(notificationRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.markAsRead(999L, "alice"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void markAllAsReadDelegatesToRepository() {
        notificationService.markAllAsRead("alice");

        verify(notificationRepository).markAllAsRead("alice");
    }
}

