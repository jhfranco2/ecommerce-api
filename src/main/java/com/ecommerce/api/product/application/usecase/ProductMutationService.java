
package com.ecommerce.api.product.application.usecase;

import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.product.application.dto.UpdateProductCommand;
import com.ecommerce.api.product.application.port.input.DeactivateProductUseCase;
import com.ecommerce.api.product.application.port.input.UpdateProductUseCase;
import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Implementa las operaciones de actualización y
 * desactivación lógica del catálogo comercial.
 */
public class ProductMutationService implements
        UpdateProductUseCase,
        DeactivateProductUseCase {

    private final ProductRepositoryPort repository;
    private final AuditPort auditPort;

    public ProductMutationService(
            ProductRepositoryPort repository,
            AuditPort auditPort
    ) {
        this.repository = repository;
        this.auditPort = auditPort;
    }

    @Override
    public ProductResult execute(UpdateProductCommand command) {

        if (command == null) {
            throw invalidRequest(
                    "Los datos de actualización son obligatorios."
            );
        }

        validateIdentifiers(command.productId(), command.actorId());

        if (command.sku() == null
                && command.name() == null
                && !command.descriptionPresent()
                && command.currentPrice() == null
                && command.active() == null) {

            throw invalidRequest(
                    "Debe proporcionar al menos un campo para actualizar."
            );
        }

        Product current = findProduct(command.productId());

        Product updated = current.update(
                command.sku() != null
                        ? command.sku()
                        : current.sku(),

                command.name() != null
                        ? command.name()
                        : current.name(),

                command.descriptionPresent()
                        ? command.description()
                        : current.description(),

                command.currentPrice() != null
                        ? command.currentPrice()
                        : current.currentPrice(),

                command.active() != null
                        ? command.active()
                        : current.active()
        );

        if (!current.sku().equals(updated.sku())) {

            repository.findBySku(updated.sku())
                    .filter(product ->
                            !product.productId().equals(current.productId())
                    )
                    .ifPresent(product -> {
                        throw new ConflictException(
                                "Ya existe un producto con el SKU indicado."
                        );
                    });
        }

        if (!current.equals(updated)) {

            Product saved = repository.save(updated);

            recordAudit(
                    command.actorId(),
                    "UPDATE",
                    current,
                    saved
            );
        }

        return repository.findByIdWithStock(command.productId())
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró el inventario del producto."
                ));
    }

    @Override
    public void execute(Long productId, Long actorId) {

        validateIdentifiers(productId, actorId);

        Product current = findProduct(productId);

        if (!current.active()) {
            return;
        }

        Product deactivated = current.deactivate();

        Product saved = repository.save(deactivated);

        recordAudit(
                actorId,
                "DEACTIVATE",
                current,
                saved
        );
    }

    /**
     * Recupera y bloquea el producto antes de modificarlo.
     */
    private Product findProduct(Long productId) {

        return repository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "El producto no está disponible."
                ));
    }

    /**
     * Valida los identificadores requeridos por la operación.
     */
    private void validateIdentifiers(
            Long productId,
            Long actorId
    ) {

        if (productId == null || productId <= 0) {
            throw invalidRequest(
                    "El identificador del producto debe ser mayor que cero."
            );
        }

        if (actorId == null || actorId <= 0) {
            throw invalidRequest(
                    "El identificador del usuario responsable es inválido."
            );
        }
    }

    /**
     * Registra el estado anterior y posterior del producto.
     */
    private void recordAudit(
            Long actorId,
            String action,
            Product previous,
            Product current
    ) {

        auditPort.record(
                actorId,
                action,
                "products",
                current.productId(),
                buildAuditData(previous),
                buildAuditData(current)
        );
    }

    /**
     * Construye una representación explícita y segura
     * de los atributos comerciales auditados.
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

    private BusinessException invalidRequest(String message) {
        return new BusinessException("INVALID_REQUEST", message);
    }
}
