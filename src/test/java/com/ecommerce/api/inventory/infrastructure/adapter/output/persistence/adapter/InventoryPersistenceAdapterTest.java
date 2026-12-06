
package com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.adapter;

import com.ecommerce.api.inventory.domain.model.Inventory;
import com.ecommerce.api.inventory.domain.model.InventoryMovement;
import com.ecommerce.api.inventory.domain.model.MovementType;
import com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.entity.InventoryEntity;
import com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.entity.InventoryMovementEntity;
import com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.mapper.InventoryPersistenceMapper;
import com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.repository.InventoryJpaRepository;
import com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.repository.InventoryMovementJpaRepository;

import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mapstruct.factory.Mappers;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryPersistenceAdapterTest {

    @Mock
    private InventoryJpaRepository inventoryRepository;

    @Mock
    private InventoryMovementJpaRepository movementRepository;

    private InventoryPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {

        adapter = new InventoryPersistenceAdapter(
                inventoryRepository,
                movementRepository,
                Mappers.getMapper(InventoryPersistenceMapper.class)
        );
    }

    @Test
    @DisplayName("Debe consultar el saldo persistido")
    void shouldFindInventory() {

        when(inventoryRepository.findById(1L))
                .thenReturn(Optional.of(
                        new InventoryEntity(1L, 20)
                ));

        assertThat(adapter.findByProductId(1L))
                .contains(new Inventory(1L, 20));
    }

    @Test
    @DisplayName("Debe consultar el saldo para su modificación")
    void shouldFindInventoryForUpdate() {

        when(inventoryRepository.findByProductIdForUpdate(1L))
                .thenReturn(Optional.of(
                        new InventoryEntity(1L, 20)
                ));

        assertThat(adapter.findByProductIdForUpdate(1L))
                .contains(new Inventory(1L, 20));
    }

    @Test
    @DisplayName("Debe actualizar el saldo de inventario")
    void shouldUpdateStock() {

        when(inventoryRepository.updateStock(1L, 25))
                .thenReturn(1);

        adapter.updateStock(new Inventory(1L, 25));

        verify(inventoryRepository).updateStock(1L, 25);
    }

    @Test
    @DisplayName("Debe rechazar la actualización de un saldo inexistente")
    void shouldRejectMissingStockUpdate() {

        when(inventoryRepository.updateStock(99L, 20))
                .thenReturn(0);

        assertThatThrownBy(() ->
                adapter.updateStock(new Inventory(99L, 20))
        ).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Debe persistir el movimiento de inventario")
    void shouldSaveMovement() {

        InventoryMovement movement = new InventoryMovement(
                null, 1L, null, 5L,
                MovementType.RECEIPT, 20,
                "Entrada",
                Instant.parse("2026-12-06T18:00:00Z")
        );

        when(movementRepository.saveAndFlush(
                any(InventoryMovementEntity.class)
        )).thenReturn(buildEntity());

        InventoryMovement saved = adapter.saveMovement(movement);

        assertThat(saved.movementId()).isEqualTo(10L);
        assertThat(saved.quantityChange()).isEqualTo(20);
        assertThat(saved.occurredAt())
                .isEqualTo(movement.occurredAt());

        verify(movementRepository).saveAndFlush(argThat(entity ->
                entity.getProductId().equals(1L)
                        && entity.getMovementId() == null
                        && entity.getQuantityChange() == 20
        ));
    }

    @Test
    @DisplayName("Debe consultar el historial ordenado y paginado")
    void shouldFindMovements() {

        PageRequest pageable = PageRequest.of(
                0,
                20,
                Sort.by(
                        Sort.Direction.DESC,
                        "occurredAt",
                        "movementId"
                )
        );

        when(movementRepository.findByProductId(1L, pageable))
                .thenReturn(new PageImpl<>(
                        List.of(buildEntity()),
                        pageable,
                        1
                ));

        var result = adapter.findMovements(1L, 0, 20);

        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.items()).hasSize(1);
        assertThat(result.items().get(0).movementId())
                .isEqualTo(10L);
    }

    private InventoryMovementEntity buildEntity() {

        return new InventoryMovementEntity(
                10L,
                1L,
                null,
                5L,
                MovementType.RECEIPT,
                20,
                "Entrada",
                LocalDateTime.parse("2026-12-06T18:00:00")
        );
    }
}
