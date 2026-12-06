
package com.ecommerce.api.product.application.dto;

import com.ecommerce.api.product.domain.model.Product;

/**
 * Representa el resultado de una consulta del catálogo,
 * incluyendo la información comercial del producto
 * y sus existencias disponibles.
 *
 * @param product modelo de dominio del producto
 * @param availableStock cantidad de unidades disponibles
 */
public record ProductResult(
        Product product,
        int availableStock
) {
}
