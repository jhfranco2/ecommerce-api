
package com.ecommerce.api.product.application.port.input;

import com.ecommerce.api.product.application.dto.ProductResult;

/**
 * Define el caso de uso para consultar un producto
 * del catálogo comercial mediante su identificador.
 */
public interface GetProductUseCase {

    /**
     * Consulta la información comercial y las existencias
     * disponibles de un producto.
     * <p>
     * Los productos inactivos únicamente pueden ser
     * consultados por usuarios administradores.
     *
     * @param productId identificador del producto
     * @param administrator indica si el usuario tiene
     *                      permisos de administrador
     * @return información comercial y saldo de inventario
     */
    ProductResult execute(
            Long productId,
            boolean administrator
    );
}
