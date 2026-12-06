
package com.ecommerce.api.product.infrastructure.adapter.input.rest.mapper;

import com.ecommerce.api.product.application.dto.CreateProductCommand;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.request.CreateProductRequest;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.response.ProductResponse;
import com.ecommerce.api.product.application.dto.UpdateProductCommand;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.request.UpdateProductRequest;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Define las conversiones entre los objetos de la
 * interfaz REST y los modelos de aplicación y dominio
 * del catálogo de productos.
 */
@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface ProductRestMapper {

    /**
     * Construye el comando de creación a partir de la
     * solicitud HTTP y del usuario responsable.
     *
     * @param request datos comerciales del producto
     * @param actorId identificador del usuario autenticado
     * @return comando de creación del producto
     */
    @Mapping(source = "actorId", target = "actorId")
    CreateProductCommand toCommand(
            CreateProductRequest request,
            Long actorId
    );

    /**
     * Construye la respuesta comercial del producto
     * incluyendo sus existencias disponibles.
     *
     * @param product modelo de dominio del producto
     * @param availableStock cantidad de unidades disponibles
     * @return representación REST del producto
     */
    @Mapping(source = "availableStock", target = "availableStock")
    ProductResponse toResponse(
            Product product,
            int availableStock
    );

    /**
     * Construye el comando de actualización parcial.
     */
    @Mapping(source = "productId", target = "productId")
    @Mapping(source = "actorId", target = "actorId")
    UpdateProductCommand toUpdateCommand(
            UpdateProductRequest request,
            Long productId,
            Long actorId
    );
}
