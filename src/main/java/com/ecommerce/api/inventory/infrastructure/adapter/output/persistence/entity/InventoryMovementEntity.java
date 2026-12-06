
package com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.entity;

import com.ecommerce.api.inventory.domain.model.MovementType;

import jakarta.persistence.*;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Representa los movimientos históricos de inventario.
 */
@Entity
@Table(name = "inventory_movements")
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InventoryMovementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "movement_id")
    private Long movementId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "order_item_id")
    private Long orderItemId;

    @Column(name = "user_id")
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "movement_type",
            nullable = false,
            columnDefinition = "ENUM('RECEIPT','SALE','ADJUSTMENT')"
    )
    private MovementType movementType;

    @Column(name = "quantity_change", nullable = false)
    private int quantityChange;

    @Column(length = 255)
    private String reason;

    @Column(
            name = "occurred_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime occurredAt;
}
