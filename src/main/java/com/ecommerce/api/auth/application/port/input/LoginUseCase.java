package com.ecommerce.api.auth.application.port.input;

import com.ecommerce.api.auth.application.dto.LoginCommand;
import com.ecommerce.api.auth.application.dto.TokenResult;

/**
 * Define la autenticación mediante correo y contraseña.
 */
public interface LoginUseCase {

    TokenResult execute(LoginCommand command);
}