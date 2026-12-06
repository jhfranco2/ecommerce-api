
package com.ecommerce.api.inventory.domain.model;

import com.ecommerce.api.shared.domain.exception.BusinessException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.*;

class InventoryMovementTest {

    private static final Instant NOW =
            Instant.parse("2026-12-06T18:00:00Z");

    @Test
    @DisplayName("Debe representar una venta asociada a una orden")
    void shouldRepresentSale() {

        InventoryMovement movement = new InventoryMovement(
                null, 1L, 10L, 5L,
                MovementType.SALE, -2, "Venta", NOW
        );

        assertThat(movement.orderItemId()).isEqualTo(10L);
        assertThat(movement.quantityChange()).isEqualTo(-2);
    }

    @ParameterizedTest
    @CsvSource({
            "SALE,1,10",
            "SALE,-1,",
            "RECEIPT,-1,",
            "RECEIPT,1,10",
            "ADJUSTMENT,0,",
            "ADJUSTMENT,-1,10"
    })
    @DisplayName("Debe rechazar combinaciones de movimientos inválidas")
    void shouldRejectInvalidMovement(
            MovementType type,
            int quantity,
            Long orderItemId
    ) {

        assertThatThrownBy(() -> new InventoryMovement(
                null, 1L, orderItemId, 5L,
                type, quantity, "Prueba", NOW
        )).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Debe normalizar el motivo administrativo")
    void shouldNormalizeReason() {

        InventoryMovement movement =
                InventoryMovement.createAdministrative(
                        1L, 5L, MovementType.RECEIPT,
                        20, "  Entrada  ", NOW
                );

        assertThat(movement.reason()).isEqualTo("Entrada");
        assertThat(movement.orderItemId()).isNull();
    }

    @Test
    @DisplayName("Debe rechazar un motivo demasiado extenso")
    void shouldRejectOversizedReason() {

        assertThatThrownBy(() ->
                InventoryMovement.createAdministrative(
                        1L, 5L, MovementType.RECEIPT,
                        20, "A".repeat(256), NOW
                )
        ).isInstanceOf(BusinessException.class);
    }
}
