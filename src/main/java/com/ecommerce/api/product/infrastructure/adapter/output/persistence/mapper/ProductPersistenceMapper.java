
package com.ecommerce.api.product.infrastructure.adapter.output.persistence.mapper;

import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.product.infrastructure.adapter.output.persistence.entity.ProductEntity;
import com.ecommerce.api.product.infrastructure.adapter.output.persistence.projection.ProductWithStockProjection;

import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Define las conversiones entre los modelos de dominio,
 * las entidades de persistencia y las proyecciones
 * del catálogo de productos.
 */
@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface ProductPersistenceMapper {

    /**
     * Convierte una entidad de persistencia en un modelo de dominio.
     *
     * @param entity entidad de persistencia
     * @return producto de dominio
     */
    Product toDomain(ProductEntity entity);

    /**
     * Convierte un modelo de dominio en una entidad de persistencia.
     *
     * @param product producto de dominio
     * @return entidad de persistencia
     */
    ProductEntity toEntity(Product product);

    /**
     * Convierte los datos comerciales de una proyección
     * en un modelo de dominio.
     *
     * @param projection proyección del producto
     * @return producto de dominio
     */
    Product toDomainFromProjection(
            ProductWithStockProjection projection
    );

    /**
     * Construye el resultado de una consulta comercial
     * incluyendo las existencias disponibles.
     *
     * @param projection proyección del producto y su inventario
     * @return información comercial y saldo de inventario
     */
    default ProductResult toResult(
            ProductWithStockProjection projection
    ) {

        if (projection == null) {
            return null;
        }

        if (projection.getActive() == null
                || projection.getAvailableStock() == null) {

            throw new IllegalStateException(
                    "La proyección del producto contiene datos incompletos."
            );
        }

        return new ProductResult(
                toDomainFromProjection(projection),
                projection.getAvailableStock()
        );
    }
}
