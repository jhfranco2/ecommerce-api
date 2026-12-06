package com.ecommerce.api.inventory.application.dto;

import com.ecommerce.api.inventory.domain.model.InventoryMovement;

import java.util.List;

/**
 * Representa el historial paginado de movimientos.
 */
public record MovementPage(
        List<InventoryMovement> items,
        int page,
        int size,
        long totalElements
) {

    public MovementPage {
        items = List.copyOf(items);
    }
}