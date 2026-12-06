
package com.ecommerce.api.inventory.application.usecase;

import com.ecommerce.api.inventory.application.dto.CreateMovementCommand;
import com.ecommerce.api.inventory.application.dto.MovementPage;
import com.ecommerce.api.inventory.application.port.output.InventoryRepositoryPort;
import com.ecommerce.api.inventory.domain.model.Inventory;
import com.ecommerce.api.inventory.domain.model.InventoryMovement;
import com.ecommerce.api.inventory.domain.model.MovementType;

import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    private static final Instant NOW =
            Instant.parse("2026-12-06T18:00:00Z");

    @Mock
    private InventoryRepositoryPort repository;

    @Mock
    private AuditPort auditPort;

    private InventoryService service;

    @BeforeEach
    void setUp() {

        service = new InventoryService(
                repository,
                auditPort,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    @DisplayName("Debe consultar el inventario de un producto")
    void shouldGetInventory() {

        Inventory expected = new Inventory(1L, 20);

        when(repository.findByProductId(1L))
                .thenReturn(Optional.of(expected));

        assertThat(service.getInventory(1L))
                .isEqualTo(expected);
    }

    @Test
    @DisplayName("Debe rechazar un inventario inexistente")
    void shouldRejectMissingInventory() {

        when(repository.findByProductId(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getInventory(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Debe consultar el historial paginado")
    void shouldListMovements() {

        MovementPage expected = new MovementPage(
                List.of(),
                0,
                20,
                0
        );

        when(repository.findByProductId(1L))
                .thenReturn(Optional.of(new Inventory(1L, 0)));

        when(repository.findMovements(1L, 0, 20))
                .thenReturn(expected);

        assertThat(service.listMovements(1L, 0, 20))
                .isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "RECEIPT,0,20,20",
            "ADJUSTMENT,20,5,25",
            "ADJUSTMENT,20,-5,15"
    })
    @DisplayName("Debe actualizar el saldo, registrar movimiento y auditoría")
    void shouldCreateMovement(
            MovementType type,
            int initialStock,
            int quantity,
            int expectedStock
    ) {

        Inventory current = new Inventory(1L, initialStock);

        InventoryMovement saved = new InventoryMovement(
                10L,
                1L,
                null,
                5L,
                type,
                quantity,
                "Movimiento de prueba",
                NOW
        );

        when(repository.findByProductIdForUpdate(1L))
                .thenReturn(Optional.of(current));

        when(repository.saveMovement(any(InventoryMovement.class)))
                .thenReturn(saved);

        CreateMovementCommand command = new CreateMovementCommand(
                1L,
                5L,
                type,
                quantity,
                "Movimiento de prueba"
        );

        assertThat(service.createMovement(command))
                .isEqualTo(saved);

        verify(repository).updateStock(
                new Inventory(1L, expectedStock)
        );

        verify(repository).saveMovement(argThat(movement ->
                movement.movementId() == null
                        && movement.orderItemId() == null
                        && movement.quantityChange() == quantity
                        && movement.occurredAt().equals(NOW)
        ));

        verify(auditPort).record(
                eq(5L),
                eq("UPDATE"),
                eq("inventory"),
                eq(1L),

                argThat(data ->
                        Integer.valueOf(initialStock)
                                .equals(data.get("availableStock"))
                ),

                argThat(data ->
                        Integer.valueOf(expectedStock)
                                .equals(data.get("availableStock"))
                                && Long.valueOf(10L)
                                .equals(data.get("movementId"))
                )
        );
    }

    @Test
    @DisplayName("Debe rechazar un ajuste que produzca saldo negativo")
    void shouldRejectInsufficientStock() {

        when(repository.findByProductIdForUpdate(1L))
                .thenReturn(Optional.of(new Inventory(1L, 5)));

        assertThatThrownBy(() -> service.createMovement(
                command(MovementType.ADJUSTMENT, -6)
        )).isInstanceOf(ConflictException.class);

        verify(repository, never()).updateStock(any());
        verify(repository, never()).saveMovement(any());
        verifyNoInteractions(auditPort);
    }

    @ParameterizedTest
    @CsvSource({
            "RECEIPT,0",
            "RECEIPT,-5",
            "ADJUSTMENT,0",
            "SALE,-5"
    })
    @DisplayName("Debe rechazar movimientos administrativos inválidos")
    void shouldRejectInvalidMovement(
            MovementType type,
            int quantity
    ) {

        assertThatThrownBy(() ->
                service.createMovement(command(type, quantity))
        ).isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository, auditPort);
    }

    @ParameterizedTest
    @CsvSource({
            "-1,20",
            "0,0",
            "0,101",
            "2147483647,100"
    })
    @DisplayName("Debe rechazar parámetros de paginación inválidos")
    void shouldRejectInvalidPagination(int page, int size) {

        assertThatThrownBy(() ->
                service.listMovements(1L, page, size)
        ).isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Debe rechazar un movimiento sin motivo")
    void shouldRejectMissingReason() {

        CreateMovementCommand command = new CreateMovementCommand(
                1L, 5L, MovementType.RECEIPT, 20, null
        );

        assertThatThrownBy(() -> service.createMovement(command))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository, auditPort);
    }

    @Test
    @DisplayName("Debe rechazar un comando nulo")
    void shouldRejectNullCommand() {

        assertThatThrownBy(() -> service.createMovement(null))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository, auditPort);
    }

    @Test
    @DisplayName("Debe rechazar un movimiento de un producto inexistente")
    void shouldRejectMovementForMissingProduct() {

        when(repository.findByProductIdForUpdate(1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createMovement(
                command(MovementType.RECEIPT, 20)
        )).isInstanceOf(ResourceNotFoundException.class);

        verify(repository, never()).updateStock(any());
        verify(repository, never()).saveMovement(any());
        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("No debe auditar un movimiento cuya persistencia falla")
    void shouldNotAuditWhenMovementFails() {

        when(repository.findByProductIdForUpdate(1L))
                .thenReturn(Optional.of(new Inventory(1L, 0)));

        when(repository.saveMovement(any()))
                .thenThrow(new IllegalStateException(
                        "Error de persistencia"
                ));

        assertThatThrownBy(() -> service.createMovement(
                command(MovementType.RECEIPT, 20)
        )).isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(auditPort);
    }

    private CreateMovementCommand command(
            MovementType type,
            int quantity
    ) {

        return new CreateMovementCommand(
                1L,
                5L,
                type,
                quantity,
                "Movimiento de prueba"
        );
    }
}
