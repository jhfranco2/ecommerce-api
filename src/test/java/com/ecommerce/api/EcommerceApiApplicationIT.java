
package com.ecommerce.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Verifica la inicialización del contexto de la aplicación
 * utilizando una instancia aislada de MySQL.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class EcommerceApiApplicationIT {

	@Test
	@DisplayName("Debe iniciar correctamente el contexto de la aplicación")
	void contextLoads() {
		// La prueba verifica que el contexto se inicialice sin errores.
	}
}
