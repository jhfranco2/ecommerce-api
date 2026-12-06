
package com.ecommerce.api.product.application.usecase;

import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.product.application.dto.ProductSearchQuery;
import com.ecommerce.api.product.application.port.input.ListProductsUseCase;
import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ForbiddenException;

import java.math.BigDecimal;

/**
 * Implementa la búsqueda multicriterio del catálogo,
 * validando filtros, permisos y parámetros de paginación.
 */
public class ListProductsService implements ListProductsUseCase {

    private static final int MAX_PAGE_SIZE = 100;

    private static final BigDecimal MAX_PRICE =
            new BigDecimal("999999999999.99");

    private final ProductRepositoryPort repository;

    public ListProductsService(ProductRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public ProductPage execute(
            ProductSearchQuery query,
            boolean administrator
    ) {

        validateQuery(query);

        if (query.includeInactive() && !administrator) {
            throw new ForbiddenException(
                    "No tiene permisos para consultar productos inactivos."
            );
        }

        return repository.search(query);
    }

    /**
     * Valida los criterios de búsqueda recibidos.
     */
    private void validateQuery(ProductSearchQuery query) {

        if (query == null) {
            throw invalidRequest(
                    "Los criterios de búsqueda son obligatorios."
            );
        }

        if (query.page() < 0) {
            throw invalidRequest(
                    "El número de página no puede ser negativo."
            );
        }

        if (query.size() < 1 || query.size() > MAX_PAGE_SIZE) {
            throw invalidRequest(
                    "El tamaño de página debe estar entre 1 y 100."
            );
        }

        validateText(query.sku(), 64, "SKU");
        validateText(query.name(), 150, "nombre");

        validatePrice(query.minPrice(), "mínimo");
        validatePrice(query.maxPrice(), "máximo");

        if (query.minPrice() != null
                && query.maxPrice() != null
                && query.minPrice().compareTo(query.maxPrice()) > 0) {

            throw invalidRequest(
                    "El precio mínimo no puede superar el precio máximo."
            );
        }
    }

    /**
     * Valida un criterio de búsqueda textual opcional.
     */
    private void validateText(
            String value,
            int maxLength,
            String field
    ) {

        if (value != null
                && (value.isBlank() || value.length() > maxLength)) {

            throw invalidRequest(
                    "El filtro de " + field
                            + " debe contener entre 1 y "
                            + maxLength + " caracteres."
            );
        }
    }

    /**
     * Valida los límites y la precisión decimal de un precio.
     */
    private void validatePrice(
            BigDecimal price,
            String field
    ) {

        if (price == null) {
            return;
        }

        if (price.signum() < 0
                || price.compareTo(MAX_PRICE) > 0
                || price.stripTrailingZeros().scale() > 2) {

            throw invalidRequest(
                    "El precio " + field
                            + " debe estar dentro del rango permitido "
                            + "y contener máximo dos decimales."
            );
        }
    }

    private BusinessException invalidRequest(String message) {
        return new BusinessException("INVALID_REQUEST", message);
    }
}
