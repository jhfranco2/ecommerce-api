
package com.ecommerce.api.shared.domain.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessExceptionTest {

    @Test
    @DisplayName("Debe conservar el código y mensaje de negocio")
    void shouldPreserveBusinessError() {
        BusinessException exception = new BusinessException(
                "INVALID_REQUEST",
                "La operación no es válida."
        );

        assertThat(exception.getCode())
                .isEqualTo("INVALID_REQUEST");

        assertThat(exception.getMessage())
                .isEqualTo("La operación no es válida.");
    }

    @Test
    @DisplayName("Debe identificar un recurso inexistente")
    void shouldIdentifyMissingResource() {
        ResourceNotFoundException exception =
                new ResourceNotFoundException(
                        "El producto no existe."
                );

        assertThat(exception.getCode())
                .isEqualTo("NOT_FOUND");

        assertThat(exception.getMessage())
                .isEqualTo("El producto no existe.");
    }

    @Test
    @DisplayName("Debe identificar un conflicto de negocio")
    void shouldIdentifyBusinessConflict() {
        ConflictException exception =
                new ConflictException(
                        "El SKU ya existe."
                );

        assertThat(exception.getCode())
                .isEqualTo("CONFLICT");

        assertThat(exception.getMessage())
                .isEqualTo("El SKU ya existe.");
    }
}
