
package com.ecommerce.api.shared.infrastructure.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica la información general y el esquema
 * de autenticación documentado en OpenAPI.
 */
class OpenApiConfigurationTest {

    private final OpenApiConfiguration configuration =
            new OpenApiConfiguration();

    @Test
    @DisplayName("Debe configurar la información general de la API")
    void shouldConfigureApiInformation() {

        OpenAPI openApi = configuration.ecommerceOpenApi();

        assertThat(openApi.getInfo())
                .isNotNull();

        assertThat(openApi.getInfo().getTitle())
                .isEqualTo("API de comercio electrónico");

        assertThat(openApi.getInfo().getVersion())
                .isEqualTo("1.0.0");

        assertThat(openApi.getInfo().getDescription())
                .isNotBlank();
    }

    @Test
    @DisplayName("Debe documentar el esquema de autenticación Bearer JWT")
    void shouldConfigureBearerSecurityScheme() {

        OpenAPI openApi = configuration.ecommerceOpenApi();

        assertThat(openApi.getComponents())
                .isNotNull();

        assertThat(openApi.getComponents().getSecuritySchemes())
                .containsKey("bearerAuth");

        SecurityScheme securityScheme = openApi
                .getComponents()
                .getSecuritySchemes()
                .get("bearerAuth");

        assertThat(securityScheme.getType())
                .isEqualTo(SecurityScheme.Type.HTTP);

        assertThat(securityScheme.getScheme())
                .isEqualTo("bearer");

        assertThat(securityScheme.getBearerFormat())
                .isEqualTo("JWT");

        assertThat(securityScheme.getDescription())
                .isNotBlank();
    }
}
