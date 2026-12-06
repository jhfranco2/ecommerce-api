
package com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.adapter;

import com.ecommerce.api.inventory.application.dto.MovementPage;
import com.ecommerce.api.inventory.application.port.output.InventoryRepositoryPort;
import com.ecommerce.api.inventory.domain.model.Inventory;
import com.ecommerce.api.inventory.domain.model.InventoryMovement;
import com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.mapper.InventoryPersistenceMapper;
import com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.repository.InventoryJpaRepository;
import com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.repository.InventoryMovementJpaRepository;

import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Implementa las operaciones de persistencia de inventario.
 */
@Repository
@RequiredArgsConstructor
public class InventoryPersistenceAdapter
        implements InventoryRepositoryPort {

    private final InventoryJpaRepository inventoryRepository;
    private final InventoryMovementJpaRepository movementRepository;
    private final InventoryPersistenceMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<Inventory> findByProductId(Long productId) {

        return inventoryRepository.findById(productId)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Inventory> findByProductIdForUpdate(
            Long productId
    ) {

        return inventoryRepository
                .findByProductIdForUpdate(productId)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void updateStock(Inventory inventory) {

        int affectedRows = inventoryRepository.updateStock(
                inventory.productId(),
                inventory.availableStock()
        );

        if (affectedRows != 1) {

            throw new ResourceNotFoundException(
                    "No se encontró el inventario del producto."
            );
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public InventoryMovement saveMovement(
            InventoryMovement movement
    ) {

        return mapper.toDomain(
                movementRepository.saveAndFlush(
                        mapper.toEntity(movement)
                )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public MovementPage findMovements(
            Long productId,
            int page,
            int size
    ) {

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Direction.DESC,
                        "occurredAt",
                        "movementId"
                )
        );

        var result = movementRepository.findByProductId(
                productId,
                pageable
        );

        return new MovementPage(
                result.getContent()
                        .stream()
                        .map(mapper::toDomain)
                        .toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements()
        );
    }
}
