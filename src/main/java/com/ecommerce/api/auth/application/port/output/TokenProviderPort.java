package com.ecommerce.api.auth.application.port.output;

import com.ecommerce.api.auth.application.dto.TokenResult;
import com.ecommerce.api.user.domain.model.UserAccount;

/**
 * Define la generación de tokens de acceso.
 */
public interface TokenProviderPort {

    TokenResult generate(UserAccount user);
}