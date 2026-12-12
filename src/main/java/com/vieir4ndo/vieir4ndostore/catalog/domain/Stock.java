package com.vieir4ndo.vieir4ndostore.catalog.domain;

import com.vieir4ndo.vieir4ndostore.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = "stocks")
public class Stock extends BaseEntity {

    @OneToOne
    @JoinColumn(name = "product_id", nullable = false, unique = true)
    private Product product;

    @Column(nullable = false)
    @Builder.Default
    private int quantity = 0;

    public void increase(int amount) {
        this.quantity += amount;
    }

    public void decrease(int amount) {
        if (amount > this.quantity) {
            throw new IllegalStateException("Insufficient stock for product: " + product.getSku());
        }
        this.quantity -= amount;
    }
}

