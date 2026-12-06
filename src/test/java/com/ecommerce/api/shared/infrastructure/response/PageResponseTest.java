
package com.ecommerce.api.shared.infrastructure.response;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifica la estructura y la inmutabilidad
 * de las respuestas paginadas.
 */
class PageResponseTest {

    @Test
    @DisplayName("Debe conservar los datos de la página consultada")
    void shouldPreservePageInformation() {

        PageResponse<String> response = new PageResponse<>(
                List.of("Teclado", "Mouse"),
                0,
                20,
                35L
        );

        assertThat(response.items())
                .containsExactly("Teclado", "Mouse");

        assertThat(response.page())
                .isZero();

        assertThat(response.size())
                .isEqualTo(20);

        assertThat(response.totalElements())
                .isEqualTo(35L);
    }

    @Test
    @DisplayName("Debe permitir una página sin resultados")
    void shouldSupportEmptyPage() {

        PageResponse<String> response = new PageResponse<>(
                List.of(),
                0,
                20,
                0L
        );

        assertThat(response.items())
                .isEmpty();

        assertThat(response.totalElements())
                .isZero();
    }

    @Test
    @DisplayName("Debe evitar modificaciones sobre los elementos retornados")
    void shouldProvideImmutableItems() {

        List<String> items = new ArrayList<>();

        items.add("Teclado");

        PageResponse<String> response = new PageResponse<>(
                items,
                0,
                20,
                1L
        );

        items.add("Mouse");

        assertThat(response.items())
                .containsExactly("Teclado");

        assertThatThrownBy(
                () -> response.items().add("Audífonos")
        ).isInstanceOf(
                UnsupportedOperationException.class
        );
    }
}
