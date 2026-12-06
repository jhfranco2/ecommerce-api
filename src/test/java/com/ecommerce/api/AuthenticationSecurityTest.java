
package com.ecommerce.api;

import com.ecommerce.api.auth.application.dto.LoginCommand;
import com.ecommerce.api.auth.application.dto.TokenResult;
import com.ecommerce.api.auth.application.port.input.LoginUseCase;
import com.ecommerce.api.auth.application.port.input.RegisterCustomerUseCase;
import com.ecommerce.api.auth.infrastructure.adapter.input.rest.controller.AuthController;
import com.ecommerce.api.auth.infrastructure.adapter.input.rest.mapper.AuthRestMapperImpl;
import com.ecommerce.api.auth.infrastructure.adapter.output.security.JwtTokenAdapter;
import com.ecommerce.api.auth.infrastructure.configuration.JwtConfiguration;

import com.ecommerce.api.product.application.port.input.*;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.controller.ProductController;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.mapper.ProductRestMapperImpl;

import com.ecommerce.api.shared.infrastructure.security.SecurityConfiguration;

import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.domain.model.UserAccount;
import com.ecommerce.api.user.infrastructure.adapter.input.rest.mapper.UserRestMapperImpl;
import com.ecommerce.api.user.application.dto.UpdateUserCommand;
import com.ecommerce.api.user.application.dto.UserPage;
import com.ecommerce.api.user.application.dto.UserResult;
import com.ecommerce.api.user.application.port.input.UserManagementUseCase;
import com.ecommerce.api.user.infrastructure.adapter.input.rest.controller.UserController;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
        AuthController.class,
        ProductController.class,
        UserController.class
})
@Import({
        SecurityConfiguration.class,
        JwtConfiguration.class,
        JwtTokenAdapter.class,
        AuthRestMapperImpl.class,
        UserRestMapperImpl.class,
        ProductRestMapperImpl.class
})
class AuthenticationSecurityTest {

    private static final String PRODUCTS = "/api/v1/products";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenAdapter tokenAdapter;

    @MockitoBean
    private UserRepositoryPort repository;

    @MockitoBean
    private RegisterCustomerUseCase registerCustomerUseCase;

    @MockitoBean
    private LoginUseCase loginUseCase;

    @MockitoBean
    private CreateProductUseCase createProductUseCase;

    @MockitoBean
    private GetProductUseCase getProductUseCase;

    @MockitoBean
    private ListProductsUseCase listProductsUseCase;

    @MockitoBean
    private UpdateProductUseCase updateProductUseCase;

    @MockitoBean
    private DeactivateProductUseCase deactivateProductUseCase;

    @MockitoBean
    private UserManagementUseCase userManagementUseCase;

    @Test
    @DisplayName("Debe permitir el inicio de sesión sin autenticación previa")
    void shouldAllowPublicLogin() throws Exception {

        when(loginUseCase.execute(any(LoginCommand.class)))
                .thenReturn(new TokenResult(
                        "token-simulado",
                        "Bearer",
                        3600
                ));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "maria@example.test",
                                    "password": "MiClaveEjemplo2026!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600));
    }

    @Test
    @DisplayName("Debe rechazar una operación protegida sin token")
    void shouldRejectMissingToken() throws Exception {

        mockMvc.perform(get(PRODUCTS))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(listProductsUseCase);
    }

    @Test
    @DisplayName("Debe rechazar un token inválido")
    void shouldRejectInvalidToken() throws Exception {

        mockMvc.perform(get(PRODUCTS)
                        .header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(listProductsUseCase);
    }

    @Test
    @DisplayName("Debe impedir que un cliente cree productos")
    void shouldRejectCustomerCreation() throws Exception {

        UserAccount customer = buildUser(RoleName.CUSTOMER, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(customer));

        String token = tokenAdapter.generate(customer)
                .accessToken();

        mockMvc.perform(post(PRODUCTS)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        verifyNoInteractions(createProductUseCase);
    }

    @Test
    @DisplayName("Debe permitir que un administrador cree productos")
    void shouldAllowAdministratorCreation() throws Exception {

        UserAccount administrator = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(administrator));

        when(createProductUseCase.execute(any()))
                .thenReturn(new Product(
                        1L,
                        "TEC-001",
                        "Teclado",
                        null,
                        new BigDecimal("80000"),
                        true
                ));

        String token = tokenAdapter.generate(administrator)
                .accessToken();

        mockMvc.perform(post(PRODUCTS)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.availableStock").value(0));

        verify(createProductUseCase).execute(argThat(
                command -> command.actorId().equals(1L)
        ));
    }

    @Test
    @DisplayName("Debe rechazar un token válido de una cuenta desactivada")
    void shouldRejectInactiveAccount() throws Exception {

        UserAccount active = buildUser(RoleName.CUSTOMER, true);
        UserAccount inactive = buildUser(RoleName.CUSTOMER, false);

        String token = tokenAdapter.generate(active)
                .accessToken();

        when(repository.findById(1L))
                .thenReturn(Optional.of(inactive));

        mockMvc.perform(get(PRODUCTS)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(listProductsUseCase);
    }

    @Test
    @DisplayName("Debe utilizar el rol actual y no el rol anterior del token")
    void shouldUseCurrentRole() throws Exception {

        UserAccount administrator = buildUser(RoleName.ADMIN, true);
        UserAccount customer = buildUser(RoleName.CUSTOMER, true);

        String token = tokenAdapter.generate(administrator)
                .accessToken();

        when(repository.findById(1L))
                .thenReturn(Optional.of(customer));

        mockMvc.perform(post(PRODUCTS)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(createProductUseCase);
    }

    private UserAccount buildUser(
            RoleName role,
            boolean active
    ) {

        return new UserAccount(
                1L,
                "Usuario de prueba",
                "test@example.test",
                "hash-simulado",
                role,
                active,
                Instant.parse("2026-12-06T17:00:00Z")
        );
    }

    private String productRequest() {

        return """
                {
                    "sku": "TEC-001",
                    "name": "Teclado",
                    "currentPrice": 80000
                }
                """;
    }


    @Test
    @DisplayName("Debe permitir consultar el perfil propio como cliente")
    void shouldAllowCustomerProfile() throws Exception {

        UserAccount customer = buildUser(RoleName.CUSTOMER, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(userManagementUseCase.getCurrentUser(1L))
                .thenReturn(UserResult.from(customer));

        String token = tokenAdapter.generate(customer)
                .accessToken();

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.roleName").value("CUSTOMER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("Debe impedir que un cliente liste usuarios")
    void shouldRejectCustomerUserListing() throws Exception {

        UserAccount customer = buildUser(RoleName.CUSTOMER, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(customer));

        String token = tokenAdapter.generate(customer)
                .accessToken();

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        verifyNoInteractions(userManagementUseCase);
    }

    @Test
    @DisplayName("Debe permitir que un administrador liste usuarios")
    void shouldAllowAdministratorUserListing() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        when(userManagementUseCase.listUsers(0, 20))
                .thenReturn(new UserPage(
                        List.of(UserResult.from(admin)),
                        0,
                        20,
                        1
                ));

        String token = tokenAdapter.generate(admin)
                .accessToken();

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].roleName").value("ADMIN"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("Debe permitir actualizar una cuenta como administrador")
    void shouldAllowAdministratorUpdate() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        UpdateUserCommand command = new UpdateUserCommand(
                2L,
                "Nombre actualizado",
                null,
                null,
                null,
                1L
        );

        when(userManagementUseCase.updateUser(command))
                .thenReturn(new UserResult(
                        2L,
                        "Nombre actualizado",
                        "maria@example.test",
                        RoleName.CUSTOMER,
                        true,
                        admin.createdAt()
                ));

        String token = tokenAdapter.generate(admin)
                .accessToken();

        mockMvc.perform(patch("/api/v1/users/2")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name": "Nombre actualizado"}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nombre actualizado"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        verify(userManagementUseCase).updateUser(command);
    }

    @Test
    @DisplayName("Debe rechazar la modificación de credenciales internas")
    void shouldRejectForbiddenUserFields() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        String token = tokenAdapter.generate(admin)
                .accessToken();

        mockMvc.perform(patch("/api/v1/users/2")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"passwordHash": "hash-no-permitido"}
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userManagementUseCase);
    }

    @Test
    @DisplayName("Debe permitir desactivar una cuenta como administrador")
    void shouldAllowAdministratorDeactivation() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        String token = tokenAdapter.generate(admin)
                .accessToken();

        mockMvc.perform(delete("/api/v1/users/2")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        verify(userManagementUseCase)
                .deactivateUser(2L, 1L);
    }

    @Test
    @DisplayName("Debe permitir el registro público sin exponer credenciales")
    void shouldAllowPublicRegistration() throws Exception {

        when(registerCustomerUseCase.execute(any()))
                .thenReturn(new UserResult(
                        2L,
                        "María Pérez",
                        "maria@example.test",
                        RoleName.CUSTOMER,
                        true,
                        Instant.parse("2026-12-06T17:00:00Z")
                ));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "María Pérez",
                                "email": "maria@example.test",
                                "password": "MiClaveEjemplo2026!"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roleName").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

}
