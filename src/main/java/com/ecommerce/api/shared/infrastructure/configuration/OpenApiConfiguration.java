
package com.ecommerce.api.shared.infrastructure.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configura la información general y los mecanismos
 * de autenticación documentados en OpenAPI.
 */
@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI ecommerceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API de comercio electrónico")
                        .version("1.0.0")
                        .description("""
                                API REST para la gestión de usuarios,
                                productos, inventarios, promociones,
                                órdenes de compra, reportes y auditoría.
                                """))
                .components(new Components()
                        .addSecuritySchemes(
                                "bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("""
                                                Token de acceso obtenido
                                                al iniciar sesión.
                                                """)
                        ));
    }
}
