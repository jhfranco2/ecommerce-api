
package com.ecommerce.api.product.domain.model;

import com.ecommerce.api.shared.domain.exception.BusinessException;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Representa un producto del catálogo comercial
 * y garantiza el cumplimiento de sus reglas de negocio.
 *
 * @param productId identificador del producto
 * @param sku código comercial único
 * @param name nombre comercial
 * @param description descripción opcional
 * @param currentPrice precio de venta vigente
 * @param active estado del producto en el catálogo
 */
public record Product(
        Long productId,
        String sku,
        String name,
        String description,
        BigDecimal currentPrice,
        boolean active
) {

    private static final BigDecimal MAX_PRICE =
            new BigDecimal("999999999999.99");

    private static final int MAX_SKU_LENGTH = 64;
    private static final int MAX_NAME_LENGTH = 150;

    /**
     * Valida las condiciones requeridas para representar
     * un producto válido.
     */
    public Product {

        if (productId != null && productId <= 0) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El identificador del producto debe ser positivo."
            );
        }

        if (sku == null || sku.isBlank()) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El SKU es obligatorio."
            );
        }

        sku = sku.strip();

        if (sku.length() > MAX_SKU_LENGTH) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El SKU no puede superar los 64 caracteres."
            );
        }

        if (name == null || name.isBlank()) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El nombre del producto es obligatorio."
            );
        }

        name = name.strip();

        if (name.length() > MAX_NAME_LENGTH) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El nombre no puede superar los 150 caracteres."
            );
        }

        validatePrice(currentPrice);

        currentPrice = currentPrice.setScale(
                2,
                RoundingMode.UNNECESSARY
        );
    }

    /**
     * Crea un producto activo sin identificador persistido.
     */
    public static Product create(
            String sku,
            String name,
            String description,
            BigDecimal currentPrice
    ) {
        return new Product(
                null,
                sku,
                name,
                description,
                currentPrice,
                true
        );
    }

    /**
     * Actualiza las características comerciales del producto.
     */
    public Product update(
            String sku,
            String name,
            String description,
            BigDecimal currentPrice,
            boolean active
    ) {
        return new Product(
                productId,
                sku,
                name,
                description,
                currentPrice,
                active
        );
    }

    /**
     * Retira el producto del catálogo sin eliminar su historial.
     */
    public Product deactivate() {

        if (!active) {
            return this;
        }

        return new Product(
                productId,
                sku,
                name,
                description,
                currentPrice,
                false
        );
    }

    /**
     * Verifica que el precio sea compatible con las
     * restricciones monetarias del catálogo.
     */
    private static void validatePrice(BigDecimal price) {

        if (price == null) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El precio es obligatorio."
            );
        }

        if (price.signum() < 0) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El precio no puede ser negativo."
            );
        }

        if (price.compareTo(MAX_PRICE) > 0) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El precio supera el valor máximo permitido."
            );
        }

        if (price.stripTrailingZeros().scale() > 2) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El precio admite máximo dos decimales."
            );
        }
    }
}
