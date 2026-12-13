package com.vieir4ndo.vieir4ndostore.notification.repository;

import com.vieir4ndo.vieir4ndostore.notification.domain.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByUserUsernameOrderByCreatedAtDesc(String username, Pageable pageable);

    long countByUserUsernameAndReadFalse(String username);

    @Modifying
    @Query("update Notification n set n.read = true where n.user.username = :username and n.read = false")
    int markAllAsRead(@Param("username") String username);
}

