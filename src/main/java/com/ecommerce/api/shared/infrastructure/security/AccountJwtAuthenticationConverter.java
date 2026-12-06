
package com.ecommerce.api.shared.infrastructure.security;

import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.UserAccount;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;

/**
 * Construye la autenticación a partir de un JWT validado
 * y del estado actual de la cuenta de usuario.
 */
public class AccountJwtAuthenticationConverter
        implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepositoryPort repository;

    public AccountJwtAuthenticationConverter(
            UserRepositoryPort repository
    ) {
        this.repository = repository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {

        long userId;

        try {

            userId = Long.parseLong(jwt.getSubject());

        } catch (NumberFormatException exception) {

            throw invalidToken();
        }

        if (userId <= 0) {
            throw invalidToken();
        }

        UserAccount user = repository.findById(userId)
                .filter(UserAccount::active)
                .orElseThrow(this::invalidToken);

        return new JwtAuthenticationToken(
                jwt,
                List.of(
                        new SimpleGrantedAuthority(
                                "ROLE_" + user.roleName().name()
                        )
                ),
                String.valueOf(userId)
        );
    }

    private OAuth2AuthenticationException invalidToken() {

        return new OAuth2AuthenticationException(
                new OAuth2Error("invalid_token"),
                "La cuenta no está disponible."
        );
    }
}
