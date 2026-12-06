
package com.ecommerce.api.shared.domain.exception;

/**
 * Representa un conflicto con el estado actual de un recurso.
 */
public class ConflictException extends BusinessException {

    public ConflictException(String message) {
        super("CONFLICT", message);
    }
}
