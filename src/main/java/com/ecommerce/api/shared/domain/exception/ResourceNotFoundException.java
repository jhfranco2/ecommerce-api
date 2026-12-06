package com.ecommerce.api.shared.domain.exception;

/**
 * Representa la ausencia de un recurso solicitado.
 */
public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String message) {
        super("NOT_FOUND", message);
    }
}
