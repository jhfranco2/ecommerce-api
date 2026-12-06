
package com.ecommerce.api;

import com.ecommerce.api.auth.application.dto.LoginCommand;
import com.ecommerce.api.auth.application.dto.TokenResult;
import com.ecommerce.api.auth.application.port.input.LoginUseCase;
import com.ecommerce.api.auth.application.port.input.RegisterCustomerUseCase;
import com.ecommerce.api.auth.infrastructure.adapter.input.rest.controller.AuthController;
import com.ecommerce.api.auth.infrastructure.adapter.input.rest.mapper.AuthRestMapperImpl;
import com.ecommerce.api.auth.infrastructure.adapter.output.security.JwtTokenAdapter;
import com.ecommerce.api.auth.infrastructure.configuration.JwtConfiguration;
import com.ecommerce.api.inventory.application.dto.CreateMovementCommand;
import com.ecommerce.api.inventory.application.dto.MovementPage;
import com.ecommerce.api.inventory.application.port.input.InventoryUseCase;
import com.ecommerce.api.inventory.domain.model.Inventory;
import com.ecommerce.api.inventory.domain.model.InventoryMovement;
import com.ecommerce.api.inventory.domain.model.MovementType;
import com.ecommerce.api.inventory.infrastructure.adapter.input.rest.controller.InventoryController;
import com.ecommerce.api.inventory.infrastructure.adapter.input.rest.mapper.InventoryRestMapperImpl;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.product.application.port.input.*;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.controller.ProductController;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.mapper.ProductRestMapperImpl;
import com.ecommerce.api.promotion.application.dto.PromotionCommand;
import com.ecommerce.api.promotion.application.dto.PromotionPage;
import com.ecommerce.api.promotion.application.port.input.PromotionUseCase;
import com.ecommerce.api.promotion.domain.model.PromotionWindow;
import com.ecommerce.api.promotion.infrastructure.adapter.input.rest.controller.PromotionController;
import com.ecommerce.api.promotion.infrastructure.adapter.input.rest.mapper.PromotionRestMapperImpl;
import com.ecommerce.api.shared.infrastructure.security.SecurityConfiguration;
import com.ecommerce.api.inventory.infrastructure.adapter.input.rest.mapper.InventoryRestMapperImpl;
import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.domain.model.UserAccount;
import com.ecommerce.api.user.infrastructure.adapter.input.rest.mapper.UserRestMapperImpl;
import com.ecommerce.api.user.application.dto.UpdateUserCommand;
import com.ecommerce.api.user.application.dto.UserPage;
import com.ecommerce.api.user.application.dto.UserResult;
import com.ecommerce.api.user.application.port.input.UserManagementUseCase;
import com.ecommerce.api.user.infrastructure.adapter.input.rest.controller.UserController;
import com.ecommerce.api.order.application.dto.CreateOrderCommand;
import com.ecommerce.api.order.application.dto.OrderPage;
import com.ecommerce.api.order.application.port.input.OrderUseCase;
import com.ecommerce.api.order.domain.model.Order;
import com.ecommerce.api.order.domain.model.OrderItem;
import com.ecommerce.api.order.domain.model.OrderSummary;
import com.ecommerce.api.order.domain.model.OrderType;
import com.ecommerce.api.order.infrastructure.adapter.input.rest.controller.OrderController;
import com.ecommerce.api.order.infrastructure.adapter.input.rest.mapper.OrderRestMapperImpl;
import com.ecommerce.api.report.application.dto.CustomerFrequency;
import com.ecommerce.api.report.application.dto.ProductSales;
import com.ecommerce.api.report.application.port.input.ReportUseCase;
import com.ecommerce.api.report.infrastructure.adapter.input.rest.controller.ReportController;
import com.ecommerce.api.report.infrastructure.adapter.input.rest.mapper.ReportRestMapperImpl;

import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;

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
        UserController.class,
        InventoryController.class,
        PromotionController.class,
        OrderController.class,
        ReportController.class
})
@Import({
        SecurityConfiguration.class,
        JwtConfiguration.class,
        JwtTokenAdapter.class,
        AuthRestMapperImpl.class,
        UserRestMapperImpl.class,
        ProductRestMapperImpl.class,
        InventoryRestMapperImpl.class,
        PromotionRestMapperImpl.class,
        OrderRestMapperImpl.class,
        ReportRestMapperImpl.class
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

    @MockitoBean
    private InventoryUseCase inventoryUseCase;

    @MockitoBean
    private PromotionUseCase promotionUseCase;

    @MockitoBean
    private OrderUseCase orderUseCase;

    @MockitoBean
    private ReportUseCase reportUseCase;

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


    @Test
    @DisplayName("Debe consultar el inventario como administrador")
    void shouldAllowAdministratorInventory() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        when(inventoryUseCase.getInventory(1L))
                .thenReturn(new Inventory(1L, 20));

        String token = tokenAdapter.generate(admin).accessToken();

        mockMvc.perform(get("/api/v1/products/1/inventory")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableStock").value(20));
    }

    @Test
    @DisplayName("Debe impedir que un cliente consulte el inventario administrativo")
    void shouldRejectCustomerInventory() throws Exception {

        UserAccount customer = buildUser(RoleName.CUSTOMER, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(customer));

        String token = tokenAdapter.generate(customer).accessToken();

        mockMvc.perform(get("/api/v1/products/1/inventory")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        verifyNoInteractions(inventoryUseCase);
    }

    @Test
    @DisplayName("Debe registrar una entrada de mercancía")
    void shouldAllowInventoryMovement() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        CreateMovementCommand command = new CreateMovementCommand(
                1L, 1L, MovementType.RECEIPT,
                20, "Entrada"
        );

        when(inventoryUseCase.createMovement(command))
                .thenReturn(new InventoryMovement(
                        10L, 1L, null, 1L,
                        MovementType.RECEIPT, 20, "Entrada",
                        Instant.parse("2026-12-06T18:00:00Z")
                ));

        String token = tokenAdapter.generate(admin).accessToken();

        mockMvc.perform(post("/api/v1/products/1/inventory/movements")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "movementType": "RECEIPT",
                                "quantityChange": 20,
                                "reason": "Entrada"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.movementId").value(10))
                .andExpect(jsonPath("$.quantityChange").value(20));

        verify(inventoryUseCase).createMovement(command);
    }

    @Test
    @DisplayName("Debe consultar el historial de movimientos")
    void shouldListInventoryMovements() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        when(inventoryUseCase.listMovements(1L, 0, 20))
                .thenReturn(new MovementPage(
                        List.of(),
                        0,
                        20,
                        0
                ));

        String token = tokenAdapter.generate(admin).accessToken();

        mockMvc.perform(
                        get("/api/v1/products/1/inventory/movements")
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.items").isArray());
    }

    @Test
    @DisplayName("Debe rechazar cantidades decimales")
    void shouldRejectDecimalInventoryQuantity() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        String token = tokenAdapter.generate(admin).accessToken();

        mockMvc.perform(post("/api/v1/products/1/inventory/movements")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "movementType": "RECEIPT",
                                "quantityChange": 2.5,
                                "reason": "Entrada"
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(inventoryUseCase);
    }

    @Test
    @DisplayName("Debe retornar HTTP 409 cuando el saldo es insuficiente")
    void shouldRejectInsufficientInventoryStock() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        when(inventoryUseCase.createMovement(any()))
                .thenThrow(new ConflictException(
                        "No existen unidades suficientes en inventario."
                ));

        String token = tokenAdapter.generate(admin).accessToken();

        mockMvc.perform(post("/api/v1/products/1/inventory/movements")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "movementType": "ADJUSTMENT",
                                "quantityChange": -50,
                                "reason": "Ajuste"
                            }
                            """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }


    @Test
    @DisplayName("Debe permitir consultar promociones como administrador")
    void shouldListPromotionsAsAdministrator() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        when(promotionUseCase.listPromotions(0, 20))
                .thenReturn(new PromotionPage(
                        List.of(buildPromotion()),
                        0, 20, 1
                ));

        String token = tokenAdapter.generate(admin).accessToken();

        mockMvc.perform(get("/api/v1/promotion-windows")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Diciembre"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("Debe impedir que un cliente administre promociones")
    void shouldRejectCustomerPromotions() throws Exception {

        UserAccount customer = buildUser(RoleName.CUSTOMER, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(customer));

        String token = tokenAdapter.generate(customer).accessToken();

        mockMvc.perform(get("/api/v1/promotion-windows")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        verifyNoInteractions(promotionUseCase);
    }

    @Test
    @DisplayName("Debe consultar una promoción por identificador")
    void shouldGetPromotionAsAdministrator() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        when(promotionUseCase.getPromotion(1L))
                .thenReturn(buildPromotion());

        String token = tokenAdapter.generate(admin).accessToken();

        mockMvc.perform(get("/api/v1/promotion-windows/1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.promotionWindowId").value(1))
                .andExpect(jsonPath("$.randomDiscountPct").value(50));
    }

    @Test
    @DisplayName("Debe crear una ventana promocional")
    void shouldCreatePromotionAsAdministrator() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        when(promotionUseCase.createPromotion(any(PromotionCommand.class)))
                .thenReturn(buildPromotion());

        String token = tokenAdapter.generate(admin).accessToken();

        mockMvc.perform(post("/api/v1/promotion-windows")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(promotionRequest()))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/v1/promotion-windows/1"
                ))
                .andExpect(jsonPath("$.standardDiscountPct").value(10));

        verify(promotionUseCase).createPromotion(argThat(command ->
                command.actorId().equals(1L)
                        && command.startsAt().equals(
                        Instant.parse("2026-12-01T05:00:00Z")
                )
        ));
    }

    @Test
    @DisplayName("Debe reemplazar la configuración de una promoción")
    void shouldReplacePromotionAsAdministrator() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        when(promotionUseCase.replacePromotion(
                eq(1L),
                any(PromotionCommand.class)
        )).thenReturn(buildPromotion());

        String token = tokenAdapter.generate(admin).accessToken();

        mockMvc.perform(put("/api/v1/promotion-windows/1")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(promotionRequest()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.promotionWindowId").value(1));

        verify(promotionUseCase).replacePromotion(
                eq(1L),
                argThat(command -> command.actorId().equals(1L))
        );
    }

    @Test
    @DisplayName("Debe rechazar una ventana superpuesta")
    void shouldRejectOverlappingPromotion() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        when(promotionUseCase.createPromotion(any()))
                .thenThrow(new ConflictException(
                        "El periodo coincide con otra ventana promocional."
                ));

        String token = tokenAdapter.generate(admin).accessToken();

        mockMvc.perform(post("/api/v1/promotion-windows")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(promotionRequest()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    @DisplayName("Debe rechazar una configuración incompleta")
    void shouldRejectIncompletePromotion() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        String token = tokenAdapter.generate(admin).accessToken();

        mockMvc.perform(post("/api/v1/promotion-windows")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name": "Promoción incompleta"}
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(promotionUseCase);
    }

    private PromotionWindow buildPromotion() {

        return new PromotionWindow(
                1L,
                "Diciembre",
                Instant.parse("2026-12-01T05:00:00Z"),
                Instant.parse("2027-01-01T05:00:00Z"),
                new BigDecimal("10"),
                new BigDecimal("50"),
                new BigDecimal("5")
        );
    }

    private String promotionRequest() {

        return """
            {
                "name": "Diciembre",
                "startsAt": "2026-12-01T00:00:00-05:00",
                "endsAt": "2027-01-01T00:00:00-05:00",
                "standardDiscountPct": 10,
                "randomDiscountPct": 50,
                "frequentCustomerDiscountPct": 5
            }
            """;
    }


    @Test
    @DisplayName("Debe permitir registrar una orden como cliente")
    void shouldCreateCustomerOrder() throws Exception {

        UserAccount customer = buildUser(RoleName.CUSTOMER, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(orderUseCase.createOrder(any()))
                .thenReturn(buildOrder());

        String token = tokenAdapter.generate(customer).accessToken();

        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "orderType": "STANDARD",
                                "items": [
                                    {
                                        "productId": 1,
                                        "quantity": 2
                                    }
                                ]
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/v1/orders/10"
                ))
                .andExpect(jsonPath("$.orderId").value(10))
                .andExpect(jsonPath("$.total").value(90000))
                .andExpect(jsonPath("$.items[0].quantity").value(2));

        verify(orderUseCase).createOrder(
                new CreateOrderCommand(
                        1L,
                        OrderType.STANDARD,
                        List.of(new CreateOrderCommand.Item(1L, 2))
                )
        );
    }

    @Test
    @DisplayName("Debe rechazar la manipulación del comprador de la orden")
    void shouldRejectOrderUserManipulation() throws Exception {

        UserAccount customer = buildUser(RoleName.CUSTOMER, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(customer));

        String token = tokenAdapter.generate(customer).accessToken();

        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "orderType": "RANDOM",
                                "userId": 5
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderUseCase);
    }

    @Test
    @DisplayName("Debe consultar únicamente las compras propias")
    void shouldListOwnOrders() throws Exception {

        UserAccount customer = buildUser(RoleName.CUSTOMER, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(orderUseCase.listOrders(1L, false, 0, 20))
                .thenReturn(new OrderPage(
                        List.of(buildOrder().summary()),
                        0, 20, 1
                ));

        String token = tokenAdapter.generate(customer).accessToken();

        mockMvc.perform(get("/api/v1/orders")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(orderUseCase).listOrders(1L, false, 0, 20);
    }

    @Test
    @DisplayName("Debe permitir consultar todas las compras como administrador")
    void shouldListOrdersAsAdministrator() throws Exception {

        UserAccount administrator = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(administrator));

        when(orderUseCase.listOrders(1L, true, 0, 20))
                .thenReturn(new OrderPage(
                        List.of(),
                        0, 20, 0
                ));

        String token = tokenAdapter.generate(administrator)
                .accessToken();

        mockMvc.perform(get("/api/v1/orders")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        verify(orderUseCase).listOrders(1L, true, 0, 20);
    }

    @Test
    @DisplayName("Debe retornar HTTP 404 para una orden no disponible")
    void shouldRejectForeignOrderAccess() throws Exception {

        UserAccount customer = buildUser(RoleName.CUSTOMER, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(orderUseCase.getOrder(99L, 1L, false))
                .thenThrow(new ResourceNotFoundException(
                        "La orden no está disponible."
                ));

        String token = tokenAdapter.generate(customer).accessToken();

        mockMvc.perform(get("/api/v1/orders/99")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Debe permitir consultar el detalle de una orden propia")
    void shouldGetOwnOrder() throws Exception {

        UserAccount customer = buildUser(RoleName.CUSTOMER, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(orderUseCase.getOrder(10L, 1L, false))
                .thenReturn(buildOrder());

        String token = tokenAdapter.generate(customer).accessToken();

        mockMvc.perform(get("/api/v1/orders/10")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(10))
                .andExpect(jsonPath("$.subtotal").value(100000))
                .andExpect(jsonPath("$.discountAmount").value(10000))
                .andExpect(jsonPath("$.items").isArray());
    }

    private Order buildOrder() {

        return new Order(

                new OrderSummary(
                        10L,
                        1L,
                        Instant.parse("2026-12-06T18:00:00Z"),
                        OrderType.STANDARD,
                        1L,
                        new BigDecimal("100000.00"),
                        new BigDecimal("10.00"),
                        new BigDecimal("0.00"),
                        new BigDecimal("10000.00"),
                        new BigDecimal("90000.00")
                ),

                List.of(new OrderItem(
                        20L,
                        1L,
                        2,
                        new BigDecimal("50000.00")
                ))
        );
    }


    @Test
    @DisplayName("Debe consultar productos activos como administrador")
    void shouldReportActiveProducts() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        Product product = new Product(
                1L,
                "TEC-001",
                "Teclado",
                null,
                new BigDecimal("85000.00"),
                true
        );

        when(reportUseCase.activeProducts(0, 20))
                .thenReturn(new ProductPage(
                        List.of(new ProductResult(product, 0)),
                        0, 20, 1
                ));

        String token = tokenAdapter.generate(admin)
                .accessToken();

        mockMvc.perform(get("/api/v1/reports/active-products")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].active").value(true))
                .andExpect(jsonPath("$.items[0].availableStock").value(0));
    }

    @Test
    @DisplayName("Debe consultar el ranking de productos vendidos")
    void shouldReportTopSellingProducts() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        when(reportUseCase.topSellingProducts())
                .thenReturn(List.of(
                        new ProductSales(
                                1L, "TEC-001", "Teclado", 25
                        )
                ));

        String token = tokenAdapter.generate(admin)
                .accessToken();

        mockMvc.perform(get("/api/v1/reports/top-selling-products")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productId").value(1))
                .andExpect(jsonPath("$[0].unitsSold").value(25));
    }

    @Test
    @DisplayName("Debe consultar el ranking de compradores frecuentes")
    void shouldReportFrequentCustomers() throws Exception {

        UserAccount admin = buildUser(RoleName.ADMIN, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(admin));

        when(reportUseCase.frequentCustomers())
                .thenReturn(List.of(
                        new CustomerFrequency(
                                2L, "María Pérez", 8
                        )
                ));

        String token = tokenAdapter.generate(admin)
                .accessToken();

        mockMvc.perform(get("/api/v1/reports/frequent-customers")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(2))
                .andExpect(jsonPath("$[0].orderCount").value(8));
    }

    @Test
    @DisplayName("Debe impedir que un cliente consulte reportes")
    void shouldRejectCustomerReports() throws Exception {

        UserAccount customer = buildUser(RoleName.CUSTOMER, true);

        when(repository.findById(1L))
                .thenReturn(Optional.of(customer));

        String token = tokenAdapter.generate(customer)
                .accessToken();

        for (String path : List.of(
                "/active-products",
                "/top-selling-products",
                "/frequent-customers"
        )) {

            mockMvc.perform(get("/api/v1/reports" + path)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }

        verifyNoInteractions(reportUseCase);
    }

}
