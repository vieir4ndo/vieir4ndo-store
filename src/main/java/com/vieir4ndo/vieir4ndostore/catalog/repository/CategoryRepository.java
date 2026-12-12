package com.vieir4ndo.vieir4ndostore.catalog.repository;

import com.vieir4ndo.vieir4ndostore.catalog.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByName(String name);
}

