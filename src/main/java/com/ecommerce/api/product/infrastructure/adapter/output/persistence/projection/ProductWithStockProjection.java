
package com.ecommerce.api.product.infrastructure.adapter.output.persistence.projection;

import java.math.BigDecimal;

/**
 * Representa el resultado de una consulta que combina
 * la información comercial de un producto con sus
 * existencias disponibles en inventario.
 */
public interface ProductWithStockProjection {

    Long getProductId();

    String getSku();

    String getName();

    String getDescription();

    BigDecimal getCurrentPrice();

    Boolean getActive();

    Integer getAvailableStock();
}
