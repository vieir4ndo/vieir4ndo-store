package com.vieir4ndo.vieir4ndostore.notification.service;

import com.vieir4ndo.vieir4ndostore.common.exception.ResourceNotFoundException;
import com.vieir4ndo.vieir4ndostore.notification.domain.Notification;
import com.vieir4ndo.vieir4ndostore.notification.domain.NotificationType;
import com.vieir4ndo.vieir4ndostore.notification.dto.NotificationResponse;
import com.vieir4ndo.vieir4ndostore.notification.repository.NotificationRepository;
import com.vieir4ndo.vieir4ndostore.user.domain.User;
import com.vieir4ndo.vieir4ndostore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates and manages in-app notifications for users. Notifications are
 * typically created as a reaction to domain events (see the {@code order}
 * module listeners), but could also be triggered from other modules.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Transactional
    public void notify(String username, NotificationType type, String message) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        Notification notification = Notification.builder()
                .user(user)
                .type(type)
                .message(message)
                .build();

        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> findByUser(String username, Pageable pageable) {
        return notificationRepository.findByUserUsernameOrderByCreatedAtDesc(username, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public long countUnread(String username) {
        return notificationRepository.countByUserUsernameAndReadFalse(username);
    }

    @Transactional
    public void markAsRead(Long id, String username) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Notification", id));

        if (!notification.getUser().getUsername().equals(username)) {
            throw new AccessDeniedException("You do not have permission to access this notification");
        }

        notification.markAsRead();
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(String username) {
        notificationRepository.markAllAsRead(username);
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getMessage(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}

