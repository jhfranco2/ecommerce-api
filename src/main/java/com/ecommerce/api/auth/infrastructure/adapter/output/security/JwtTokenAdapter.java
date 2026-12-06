
package com.ecommerce.api.auth.infrastructure.adapter.output.security;

import com.ecommerce.api.auth.application.dto.TokenResult;
import com.ecommerce.api.auth.application.port.output.TokenProviderPort;
import com.ecommerce.api.user.domain.model.UserAccount;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/**
 * Genera tokens JWT firmados para usuarios autenticados.
 */
@Component
public class JwtTokenAdapter implements TokenProviderPort {

    private final JwtEncoder encoder;
    private final String issuer;
    private final long expiresIn;

    public JwtTokenAdapter(
            JwtEncoder encoder,
            @Value("${ecommerce.security.jwt.issuer}")
            String issuer,
            @Value("${ecommerce.security.jwt.expires-in}")
            long expiresIn
    ) {

        if (expiresIn <= 0) {
            throw new IllegalArgumentException(
                    "La vigencia del token debe ser mayor que cero."
            );
        }

        this.encoder = encoder;
        this.issuer = issuer;
        this.expiresIn = expiresIn;
    }

    @Override
    public TokenResult generate(UserAccount user) {

        Instant now = Instant.now()
                .truncatedTo(ChronoUnit.SECONDS);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(user.userId().toString())
                .audience(List.of("ecommerce-api"))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expiresIn))
                .id(UUID.randomUUID().toString())
                .claim("roles", List.of(user.roleName().name()))
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String token = encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        return new TokenResult(
                token,
                "Bearer",
                expiresIn
        );
    }
}
