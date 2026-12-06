
package com.ecommerce.api.auth.infrastructure.configuration;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.util.Base64;

/**
 * Configura la firma y validación criptográfica
 * de los tokens de acceso.
 */
@Configuration(proxyBeanMethods = false)
public class JwtConfiguration {

    @Bean
    public SecretKey jwtSigningKey(
            @Value("${ecommerce.security.jwt.secret-base64}")
            String secret
    ) {

        byte[] key = Base64.getDecoder().decode(secret);

        if (key.length < 32) {
            throw new IllegalStateException(
                    "La clave JWT debe contener al menos 256 bits."
            );
        }

        return new SecretKeySpec(key, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {

        return new NimbusJwtEncoder(
                new ImmutableSecret<>(jwtSigningKey)
        );
    }

    @Bean
    public JwtDecoder jwtDecoder(
            SecretKey jwtSigningKey,
            @Value("${ecommerce.security.jwt.issuer}")
            String issuer
    ) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(jwtSigningKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        OAuth2TokenValidator<Jwt> requiredClaims = jwt -> {

            if (jwt.getExpiresAt() == null
                    || jwt.getSubject() == null
                    || jwt.getAudience() == null
                    || !jwt.getAudience().contains("ecommerce-api")) {

                return OAuth2TokenValidatorResult.failure(
                        new OAuth2Error(
                                "invalid_token",
                                "El token no contiene los atributos requeridos.",
                                null
                        )
                );
            }

            return OAuth2TokenValidatorResult.success();
        };

        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        JwtValidators.createDefaultWithIssuer(issuer),
                        requiredClaims
                )
        );

        return decoder;
    }
}
