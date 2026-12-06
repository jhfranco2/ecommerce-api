package com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.entity;

import jakarta.persistence.*;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Representa el saldo persistido de inventario.
 */
@Entity
@Table(name = "inventory")
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InventoryEntity {

    @Id
    @Column(name = "product_id")
    private Long productId;

    @Column(name = "available_stock", nullable = false)
    private int availableStock;
}