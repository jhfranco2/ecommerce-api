
package com.ecommerce.api.shared.domain.exception;

/**
 * Indica que el usuario no cuenta con los permisos
 * necesarios para realizar una operación.
 */
public class ForbiddenException extends BusinessException {

    public ForbiddenException(String message) {
        super("FORBIDDEN", message);
    }
}
