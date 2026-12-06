
package com.ecommerce.api.product.application.port.input;

import com.ecommerce.api.product.application.dto.CreateProductCommand;
import com.ecommerce.api.product.domain.model.Product;

/**
 * Define el caso de uso para la creación
 * de productos en el catálogo comercial.
 */
public interface CreateProductUseCase {

    /**
     * Crea un producto activo con inventario inicial en cero
     * y registra la operación de auditoría correspondiente.
     *
     * @param command información requerida para crear el producto
     * @return producto creado con su identificador asignado
     */
    Product execute(CreateProductCommand command);
}
