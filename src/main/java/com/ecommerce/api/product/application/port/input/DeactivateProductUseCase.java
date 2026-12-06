
package com.ecommerce.api.product.application.port.input;

/**
 * Define la desactivación lógica de un producto,
 * conservando su información e historial comercial.
 */
public interface DeactivateProductUseCase {

    /**
     * Desactiva el producto indicado.
     *
     * @param productId identificador del producto
     * @param actorId identificador del usuario responsable
     */
    void execute(Long productId, Long actorId);
}
