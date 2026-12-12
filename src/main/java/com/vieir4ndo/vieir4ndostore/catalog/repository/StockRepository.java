package com.vieir4ndo.vieir4ndostore.catalog.repository;

import com.vieir4ndo.vieir4ndostore.catalog.domain.Stock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StockRepository extends JpaRepository<Stock, Long> {
    Optional<Stock> findByProductId(Long productId);
}

