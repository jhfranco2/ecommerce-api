package com.ecommerce.api.audit.infrastructure.configuration;

import com.ecommerce.api.audit.application.port.output.AuditRepositoryPort;
import com.ecommerce.api.audit.application.usecase.AuditService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import java.time.Clock;

/** Conecta los puertos del módulo y habilita la autorización por método. */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class AuditConfiguration {
    @Bean
    public AuditService auditService(AuditRepositoryPort repository) {
        return new AuditService(repository, Clock.systemUTC());
    }
}
