package com.ecommerce.api.user.application.dto;

import java.util.List;

/**
 * Representa una consulta paginada de cuentas.
 */
public record UserPage(
        List<UserResult> items,
        int page,
        int size,
        long totalElements
) {

    public UserPage {
        items = List.copyOf(items);
    }
}