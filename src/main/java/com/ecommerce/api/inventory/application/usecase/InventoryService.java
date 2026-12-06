
package com.ecommerce.api.inventory.application.usecase;

import com.ecommerce.api.inventory.application.dto.CreateMovementCommand;
import com.ecommerce.api.inventory.application.dto.MovementPage;
import com.ecommerce.api.inventory.application.port.input.InventoryUseCase;
import com.ecommerce.api.inventory.application.port.output.InventoryRepositoryPort;
import com.ecommerce.api.inventory.domain.model.Inventory;
import com.ecommerce.api.inventory.domain.model.InventoryMovement;

import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Implementa la administración de existencias
 * y el registro de movimientos de inventario.
 */
public class InventoryService implements InventoryUseCase {

    private final InventoryRepositoryPort repository;
    private final AuditPort auditPort;
    private final Clock clock;

    public InventoryService(
            InventoryRepositoryPort repository,
            AuditPort auditPort,
            Clock clock
    ) {
        this.repository = repository;
        this.auditPort = auditPort;
        this.clock = clock;
    }

    @Override
    public Inventory getInventory(Long productId) {

        validateProductId(productId);

        return repository.findByProductId(productId)
                .orElseThrow(this::inventoryNotFound);
    }

    @Override
    public MovementPage listMovements(
            Long productId,
            int page,
            int size
    ) {

        validateProductId(productId);

        if (page < 0 || size < 1 || size > 100
                || (long) page * size > Integer.MAX_VALUE) {

            throw invalidRequest(
                    "Los parámetros de paginación son inválidos."
            );
        }

        getInventory(productId);

        return repository.findMovements(
                productId,
                page,
                size
        );
    }

    @Override
    public InventoryMovement createMovement(
            CreateMovementCommand command
    ) {

        if (command == null
                || command.quantityChange() == null) {

            throw invalidRequest(
                    "Los datos del movimiento son obligatorios."
            );
        }

        validateProductId(command.productId());

        InventoryMovement movement =
                InventoryMovement.createAdministrative(
                        command.productId(),
                        command.actorId(),
                        command.movementType(),
                        command.quantityChange(),
                        command.reason(),
                        clock.instant().truncatedTo(ChronoUnit.MICROS)
                );

        Inventory current = repository
                .findByProductIdForUpdate(command.productId())
                .orElseThrow(this::inventoryNotFound);

        Inventory updated = current.applyMovement(
                command.quantityChange()
        );

        repository.updateStock(updated);

        InventoryMovement saved =
                repository.saveMovement(movement);

        auditPort.record(
                command.actorId(),
                "UPDATE",
                "inventory",
                command.productId(),

                Map.of(
                        "availableStock",
                        current.availableStock()
                ),

                Map.of(
                        "availableStock", updated.availableStock(),
                        "movementId", saved.movementId(),
                        "movementType", saved.movementType().name(),
                        "quantityChange", saved.quantityChange(),
                        "reason", saved.reason()
                )
        );

        return saved;
    }

    private void validateProductId(Long productId) {

        if (productId == null || productId <= 0) {

            throw invalidRequest(
                    "El identificador del producto debe ser mayor que cero."
            );
        }
    }

    private ResourceNotFoundException inventoryNotFound() {

        return new ResourceNotFoundException(
                "No se encontró el inventario del producto."
        );
    }

    private BusinessException invalidRequest(String message) {

        return new BusinessException(
                "INVALID_REQUEST",
                message
        );
    }
}
