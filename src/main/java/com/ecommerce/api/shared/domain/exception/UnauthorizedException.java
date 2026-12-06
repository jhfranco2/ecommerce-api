package com.ecommerce.api.shared.domain.exception;

/**
 * Indica que no fue posible autenticar al usuario.
 */
public class UnauthorizedException extends BusinessException {

    public UnauthorizedException(String message) {
        super("UNAUTHORIZED", message);
    }
}