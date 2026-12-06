
package com.ecommerce.api.inventory.domain.model;

import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.*;

class InventoryTest {

    @ParameterizedTest
    @CsvSource({
            "0,20,20",
            "20,5,25",
            "20,-5,15",
            "20,-20,0"
    })
    @DisplayName("Debe aplicar correctamente una variación de inventario")
    void shouldApplyMovement(
            int initial,
            int change,
            int expected
    ) {

        Inventory inventory = new Inventory(1L, initial);

        Inventory result = inventory.applyMovement(change);

        assertThat(result.availableStock()).isEqualTo(expected);
        assertThat(inventory.availableStock()).isEqualTo(initial);
        assertThat(result.productId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Debe rechazar un saldo resultante negativo")
    void shouldRejectNegativeStock() {

        Inventory inventory = new Inventory(1L, 5);

        assertThatThrownBy(() -> inventory.applyMovement(-6))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Debe rechazar un desbordamiento del saldo")
    void shouldRejectStockOverflow() {

        Inventory inventory = new Inventory(
                1L,
                Integer.MAX_VALUE
        );

        assertThatThrownBy(() -> inventory.applyMovement(1))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Debe rechazar una variación igual a cero")
    void shouldRejectZeroMovement() {

        assertThatThrownBy(() ->
                new Inventory(1L, 10).applyMovement(0)
        ).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Debe rechazar un identificador inválido")
    void shouldRejectInvalidProductId() {

        assertThatThrownBy(() -> new Inventory(0L, 10))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Debe rechazar un saldo inicial negativo")
    void shouldRejectInvalidInitialStock() {

        assertThatThrownBy(() -> new Inventory(1L, -1))
                .isInstanceOf(BusinessException.class);
    }
}
