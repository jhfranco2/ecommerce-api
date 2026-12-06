package com.ecommerce.api;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Configura una instancia aislada de MySQL
 * para las pruebas de integración.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	MySQLContainer<?> mysqlContainer() {

		return new MySQLContainer<>(
				DockerImageName.parse("mysql:8.4")
		).withCommand(
				"--log-bin-trust-function-creators=1"
		);
	}
}