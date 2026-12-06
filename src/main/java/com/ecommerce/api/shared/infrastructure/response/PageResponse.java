
package com.ecommerce.api.shared.infrastructure.response;

import java.util.List;

/**
 * Representa el resultado paginado de una consulta.
 *
 * @param items registros de la página consultada
 * @param page número de página comenzando desde cero
 * @param size tamaño solicitado de la página
 * @param totalElements cantidad total de registros
 * @param <T> tipo de elemento retornado
 */
public record PageResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalElements
) {

    public PageResponse {
        items = List.copyOf(items);
    }
}
