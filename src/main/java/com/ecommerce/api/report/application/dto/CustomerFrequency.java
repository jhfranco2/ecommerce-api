package com.ecommerce.api.report.application.dto;

/**
 * Representa la cantidad de compras realizadas
 * por una cuenta de usuario.
 */
public record CustomerFrequency(
        Long userId,
        String name,
        long orderCount
) {
}