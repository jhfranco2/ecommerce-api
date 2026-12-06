
package com.ecommerce.api.product.application.port.input;

import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.product.application.dto.ProductSearchQuery;

/**
 * Define la búsqueda paginada de productos
 * mediante criterios comerciales y de disponibilidad.
 */
public interface ListProductsUseCase {

    /**
     * Consulta los productos que coinciden con los filtros.
     *
     * @param query criterios de búsqueda y paginación
     * @param administrator indica si el usuario es administrador
     * @return página de productos encontrados
     */
    ProductPage execute(
            ProductSearchQuery query,
            boolean administrator
    );
}
