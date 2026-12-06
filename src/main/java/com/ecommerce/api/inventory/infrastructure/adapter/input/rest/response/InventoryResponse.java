package com.ecommerce.api.inventory.infrastructure.adapter.input.rest.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Representa el saldo disponible de un producto.
 */
@Schema(name = "Inventory")
public record InventoryResponse(

        @Schema(example = "1", minimum = "1")
        Long productId,

        @Schema(example = "20", minimum = "0")
        int availableStock
) {
}