
package com.ecommerce.api.product.application.usecase;

import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.product.application.port.input.GetProductUseCase;
import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;

/**
 * Implementa la consulta de productos del catálogo
 * y controla su visibilidad según los permisos
 * del usuario autenticado.
 */
public class GetProductService implements GetProductUseCase {

    private final ProductRepositoryPort repository;

    public GetProductService(ProductRepositoryPort repository) {
        this.repository = repository;
    }

    /**
     * Consulta un producto junto con sus existencias disponibles.
     *
     * Los productos inactivos únicamente están disponibles
     * para usuarios administradores.
     *
     * @param productId identificador del producto
     * @param administrator indica si el usuario es administrador
     * @return información comercial y existencias del producto
     */
    @Override
    public ProductResult execute(
            Long productId,
            boolean administrator
    ) {

        if (productId == null || productId <= 0) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El identificador del producto debe ser mayor que cero."
            );
        }

        return repository.findByIdWithStock(productId)
                .filter(result ->
                        administrator || result.product().active()
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "El producto no está disponible."
                ));
    }
}
