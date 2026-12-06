
package com.ecommerce.api.shared.infrastructure.response;

/**
 * Describe el incumplimiento de una validación sobre un campo.
 *
 * @param field campo que presenta el incumplimiento
 * @param message descripción de la validación
 */
public record FieldViolation(
        String field,
        String message
) {
}
