package com.vieir4ndo.vieir4ndostore.order.repository;

import com.vieir4ndo.vieir4ndostore.order.domain.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Page<Order> findByUserUsername(String username, Pageable pageable);
}

