
package com.ecommerce.api.product.application.usecase;

import com.ecommerce.api.product.application.dto.CreateProductCommand;
import com.ecommerce.api.product.application.port.input.CreateProductUseCase;
import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Implementa el caso de uso de creación de productos
 * y registra la operación de auditoría correspondiente.
 */
public class CreateProductService implements CreateProductUseCase {

    private final ProductRepositoryPort repository;
    private final AuditPort auditPort;

    public CreateProductService(
            ProductRepositoryPort repository,
            AuditPort auditPort
    ) {
        this.repository = repository;
        this.auditPort = auditPort;
    }

    @Override
    public Product execute(CreateProductCommand command) {

        validateCommand(command);

        Product product = Product.create(
                command.sku(),
                command.name(),
                command.description(),
                command.currentPrice()
        );

        validateUniqueSku(product.sku());

        Product savedProduct = repository.save(product);

        auditPort.record(
                command.actorId(),
                "CREATE",
                "products",
                savedProduct.productId(),
                null,
                buildAuditData(savedProduct)
        );

        return savedProduct;
    }

    /**
     * Verifica los datos requeridos para ejecutar la operación.
     */
    private void validateCommand(CreateProductCommand command) {

        if (command == null) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "Los datos del producto son obligatorios."
            );
        }

        if (command.actorId() == null || command.actorId() <= 0) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El identificador del usuario responsable es inválido."
            );
        }
    }

    /**
     * Verifica que el código comercial no esté registrado.
     */
    private void validateUniqueSku(String sku) {

        if (repository.findBySku(sku).isPresent()) {
            throw new ConflictException(
                    "Ya existe un producto con el SKU indicado."
            );
        }
    }

    /**
     * Construye una representación de los atributos
     * comerciales que deben quedar registrados en auditoría.
     */
    private Map<String, Object> buildAuditData(Product product) {

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("sku", product.sku());
        data.put("name", product.name());
        data.put("description", product.description());
        data.put("currentPrice", product.currentPrice());
        data.put("active", product.active());

        return data;
    }
}
