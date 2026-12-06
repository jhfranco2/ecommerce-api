
package com.ecommerce.api.product.infrastructure.adapter.input.rest.controller;

import com.ecommerce.api.product.application.dto.CreateProductCommand;
import com.ecommerce.api.product.application.port.input.CreateProductUseCase;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.mapper.ProductRestMapper;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.shared.infrastructure.exception.GlobalExceptionHandler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mapstruct.factory.Mappers;

import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.product.application.port.input.GetProductUseCase;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;
import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.product.application.dto.ProductSearchQuery;
import com.ecommerce.api.product.application.port.input.ListProductsUseCase;
import com.ecommerce.api.shared.domain.exception.ForbiddenException;
import com.ecommerce.api.product.application.dto.UpdateProductCommand;
import com.ecommerce.api.product.application.port.input.UpdateProductUseCase;
import com.ecommerce.api.product.application.port.input.DeactivateProductUseCase;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import org.springframework.security.core.Authentication;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Verifica el comportamiento HTTP del controlador
 * de productos y la integración con los componentes
 * de validación, mapeo y manejo de excepciones.
 */
@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    private static final String BASE_URL = "/api/v1/products";

    @Mock
    private CreateProductUseCase createProductUseCase;

    @Mock
    private GetProductUseCase getProductUseCase;

    @Mock
    private ListProductsUseCase listProductsUseCase;

    @Mock
    private UpdateProductUseCase updateProductUseCase;

    @Mock
    private DeactivateProductUseCase deactivateProductUseCase;

    @Captor
    private ArgumentCaptor<CreateProductCommand> commandCaptor;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        ProductRestMapper mapper =
                Mappers.getMapper(ProductRestMapper.class);

        ProductController controller = new ProductController(
                createProductUseCase,
                mapper,
                getProductUseCase,
                listProductsUseCase,
                updateProductUseCase,
                deactivateProductUseCase
        );

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(
                        new AuthenticationPrincipalArgumentResolver()
                )
                .build();

        configureAuthenticatedUser();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Debe crear un producto y retornar HTTP 201")
    void shouldCreateProduct() throws Exception {

        when(createProductUseCase.execute(
                any(CreateProductCommand.class)
        )).thenReturn(persistedProduct());

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        BASE_URL + "/1"
                ))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.sku").value("TEC-001"))
                .andExpect(jsonPath("$.name").value("Teclado"))
                .andExpect(jsonPath("$.description").hasJsonPath())
                .andExpect(jsonPath("$.description").value(nullValue()))
                .andExpect(jsonPath("$.currentPrice").value(80000))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.availableStock").value(0));

        verify(createProductUseCase)
                .execute(commandCaptor.capture());

        CreateProductCommand command = commandCaptor.getValue();

        assertThat(command.sku()).isEqualTo("TEC-001");
        assertThat(command.name()).isEqualTo("Teclado");
        assertThat(command.description()).isNull();

        assertThat(command.currentPrice())
                .isEqualByComparingTo("80000");

        assertThat(command.actorId()).isEqualTo(5L);
    }

    @Test
    @DisplayName("Debe rechazar campos obligatorios inválidos")
    void shouldRejectInvalidRequiredFields() throws Exception {

        String request = """
                {
                    "sku": "",
                    "name": " ",
                    "currentPrice": null
                }
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.violations[*].field")
                        .value(hasItems(
                                "sku",
                                "name",
                                "currentPrice"
                        )));

        verifyNoInteractions(createProductUseCase);
    }

    @Test
    @DisplayName("Debe rechazar un precio negativo")
    void shouldRejectNegativePrice() throws Exception {

        String request = """
                {
                    "sku": "TEC-001",
                    "name": "Teclado",
                    "currentPrice": -1000
                }
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[0].field")
                        .value("currentPrice"));

        verifyNoInteractions(createProductUseCase);
    }

    @Test
    @DisplayName("Debe rechazar una solicitud JSON mal formada")
    void shouldRejectMalformedJson() throws Exception {

        String request = """
                {
                    "sku": "TEC-001",
                    "name":
                }
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code")
                        .value("INVALID_REQUEST"));

        verifyNoInteractions(createProductUseCase);
    }

    @Test
    @DisplayName("Debe retornar HTTP 409 cuando el SKU está duplicado")
    void shouldReturnConflictWhenSkuExists() throws Exception {

        when(createProductUseCase.execute(
                any(CreateProductCommand.class)
        )).thenThrow(new ConflictException(
                "Ya existe un producto con el SKU indicado."
        ));

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(jsonPath("$.detail").value(
                        "Ya existe un producto con el SKU indicado."
                ));

        verify(createProductUseCase)
                .execute(any(CreateProductCommand.class));
    }

    /**
     * Configura un principal autenticado exclusivamente
     * para las pruebas aisladas del controlador.
     */
    private void configureAuthenticatedUser() {

        SecurityContextHolder.getContext()
                .setAuthentication(buildAuthentication("ADMIN"));
    }

    /**
     * Construye una solicitud válida de creación.
     */
    private String validRequest() {

        return """
                {
                    "sku": "TEC-001",
                    "name": "Teclado",
                    "description": null,
                    "currentPrice": 80000
                }
                """;
    }

    /**
     * Representa el producto retornado por el caso de uso.
     */
    private Product persistedProduct() {

        return new Product(
                1L,
                "TEC-001",
                "Teclado",
                null,
                new BigDecimal("80000.00"),
                true
        );
    }


    @Test
    @DisplayName("Debe consultar un producto activo como cliente")
    void shouldGetActiveProductAsCustomer() throws Exception {

        ProductResult result = new ProductResult(
                persistedProduct(),
                20
        );

        Authentication authentication =
                buildAuthentication("CUSTOMER");

        when(getProductUseCase.execute(1L, false))
                .thenReturn(result);

        mockMvc.perform(get(BASE_URL + "/1")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.sku").value("TEC-001"))
                .andExpect(jsonPath("$.name").value("Teclado"))
                .andExpect(jsonPath("$.currentPrice").value(80000))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.availableStock").value(20));

        verify(getProductUseCase).execute(1L, false);
    }

    @Test
    @DisplayName("Debe consultar un producto inactivo como administrador")
    void shouldGetInactiveProductAsAdministrator() throws Exception {

        ProductResult result = new ProductResult(
                persistedProduct().deactivate(),
                15
        );

        Authentication authentication =
                buildAuthentication("ADMIN");

        when(getProductUseCase.execute(1L, true))
                .thenReturn(result);

        mockMvc.perform(get(BASE_URL + "/1")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.availableStock").value(15));

        verify(getProductUseCase).execute(1L, true);
    }

    @Test
    @DisplayName("Debe retornar HTTP 404 cuando el producto no está disponible")
    void shouldReturnNotFoundWhenProductIsUnavailable() throws Exception {

        Authentication authentication =
                buildAuthentication("CUSTOMER");

        when(getProductUseCase.execute(99L, false))
                .thenThrow(new ResourceNotFoundException(
                        "El producto no está disponible."
                ));

        mockMvc.perform(get(BASE_URL + "/99")
                        .principal(authentication))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value(
                        "El producto no está disponible."
                ));

        verify(getProductUseCase).execute(99L, false);
    }

    @Test
    @DisplayName("Debe retornar HTTP 400 cuando el identificador es inválido")
    void shouldReturnBadRequestWhenProductIdIsInvalid() throws Exception {

        Authentication authentication =
                buildAuthentication("CUSTOMER");

        when(getProductUseCase.execute(0L, false))
                .thenThrow(new BusinessException(
                        "INVALID_REQUEST",
                        "El identificador del producto debe ser mayor que cero."
                ));

        mockMvc.perform(get(BASE_URL + "/0")
                        .principal(authentication))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        verify(getProductUseCase).execute(0L, false);
    }

    @Test
    @DisplayName("Debe rechazar identificadores no numéricos")
    void shouldRejectNonNumericProductId() throws Exception {

        Authentication authentication =
                buildAuthentication("CUSTOMER");

        mockMvc.perform(get(BASE_URL + "/abc")
                        .principal(authentication))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        verifyNoInteractions(getProductUseCase);
    }

    /**
     * Construye una autenticación simulada con el rol
     * requerido para cada escenario de prueba.
     *
     * @param role rol del usuario
     * @return autenticación simulada
     */
    private Authentication buildAuthentication(String role) {

        Instant now = Instant.now();

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject("5")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .build();

        return new JwtAuthenticationToken(
                jwt,
                List.of(
                        new SimpleGrantedAuthority("ROLE_" + role)
                )
        );
    }


    @Test
    @DisplayName("Debe buscar productos con filtros y paginación")
    void shouldSearchProducts() throws Exception {

        ProductPage result = new ProductPage(
                List.of(new ProductResult(persistedProduct(), 20)),
                0,
                10,
                1
        );

        ProductSearchQuery query = new ProductSearchQuery(
                null,
                "Teclado",
                new BigDecimal("50000"),
                new BigDecimal("100000"),
                true,
                false,
                0,
                10
        );

        when(listProductsUseCase.execute(query, false))
                .thenReturn(result);

        mockMvc.perform(get(BASE_URL)
                        .principal(buildAuthentication("CUSTOMER"))
                        .param("name", "Teclado")
                        .param("minPrice", "50000")
                        .param("maxPrice", "100000")
                        .param("inStock", "true")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].productId").value(1))
                .andExpect(jsonPath("$.items[0].availableStock").value(20))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(listProductsUseCase).execute(query, false);
    }

    @Test
    @DisplayName("Debe aplicar los valores predeterminados de paginación")
    void shouldApplyDefaultPagination() throws Exception {

        ProductSearchQuery query = new ProductSearchQuery(
                null, null, null, null,
                null, false, 0, 20
        );

        when(listProductsUseCase.execute(query, false))
                .thenReturn(new ProductPage(
                        List.of(), 0, 20, 0
                ));

        mockMvc.perform(get(BASE_URL)
                        .principal(buildAuthentication("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(0));

        verify(listProductsUseCase).execute(query, false);
    }

    @Test
    @DisplayName("Debe permitir incluir productos inactivos como administrador")
    void shouldSearchInactiveProductsAsAdministrator() throws Exception {

        ProductSearchQuery query = new ProductSearchQuery(
                null, null, null, null,
                null, true, 0, 20
        );

        ProductPage result = new ProductPage(
                List.of(new ProductResult(
                        persistedProduct().deactivate(), 15
                )),
                0, 20, 1
        );

        when(listProductsUseCase.execute(query, true))
                .thenReturn(result);

        mockMvc.perform(get(BASE_URL)
                        .principal(buildAuthentication("ADMIN"))
                        .param("includeInactive", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].active").value(false));

        verify(listProductsUseCase).execute(query, true);
    }

    @Test
    @DisplayName("Debe retornar HTTP 403 cuando un cliente solicita inactivos")
    void shouldRejectInactiveProductsForCustomer() throws Exception {

        ProductSearchQuery query = new ProductSearchQuery(
                null, null, null, null,
                null, true, 0, 20
        );

        when(listProductsUseCase.execute(query, false))
                .thenThrow(new ForbiddenException(
                        "No tiene permisos para consultar productos inactivos."
                ));

        mockMvc.perform(get(BASE_URL)
                        .principal(buildAuthentication("CUSTOMER"))
                        .param("includeInactive", "true"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("Debe rechazar parámetros numéricos inválidos")
    void shouldRejectInvalidSearchParameters() throws Exception {

        mockMvc.perform(get(BASE_URL)
                        .principal(buildAuthentication("CUSTOMER"))
                        .param("minPrice", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        verifyNoInteractions(listProductsUseCase);
    }

    @Test
    @DisplayName("Debe retornar HTTP 400 cuando el rango de precios es inválido")
    void shouldRejectInvalidPriceRange() throws Exception {

        ProductSearchQuery query = new ProductSearchQuery(
                null, null,
                new BigDecimal("80000"),
                new BigDecimal("20000"),
                null, false, 0, 20
        );

        when(listProductsUseCase.execute(query, false))
                .thenThrow(new BusinessException(
                        "INVALID_REQUEST",
                        "El precio mínimo no puede superar el precio máximo."
                ));

        mockMvc.perform(get(BASE_URL)
                        .principal(buildAuthentication("CUSTOMER"))
                        .param("minPrice", "80000")
                        .param("maxPrice", "20000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }


    @Test
    @DisplayName("Debe actualizar parcialmente el precio de un producto")
    void shouldUpdateProductPrice() throws Exception {

        Product updated = persistedProduct().update(
                "TEC-001",
                "Teclado",
                null,
                new BigDecimal("95000"),
                true
        );

        UpdateProductCommand command = new UpdateProductCommand(
                1L, null, null, null,
                false, new BigDecimal("95000"), null, 5L
        );

        when(updateProductUseCase.execute(command))
                .thenReturn(new ProductResult(updated, 20));

        mockMvc.perform(patch(BASE_URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"currentPrice": 95000}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPrice").value(95000))
                .andExpect(jsonPath("$.availableStock").value(20));

        verify(updateProductUseCase).execute(command);
    }

    @Test
    @DisplayName("Debe interpretar la descripción nula como eliminación")
    void shouldClearProductDescription() throws Exception {

        UpdateProductCommand command = new UpdateProductCommand(
                1L, null, null, null,
                true, null, null, 5L
        );

        when(updateProductUseCase.execute(command))
                .thenReturn(new ProductResult(
                        persistedProduct(), 20
                ));

        mockMvc.perform(patch(BASE_URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"description": null}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value(nullValue()));

        verify(updateProductUseCase).execute(command);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "[]",
            "{\"sku\":null}",
            "{\"name\":null}",
            "{\"name\":\" \"}",
            "{\"currentPrice\":null}",
            "{\"currentPrice\":\"95000\"}",
            "{\"active\":null}",
            "{\"active\":\"true\"}",
            "{\"availableStock\":20}",
            "{\"actorId\":5}"
    })
    @DisplayName("Debe rechazar solicitudes PATCH inválidas")
    void shouldRejectInvalidPatch(String body) throws Exception {

        mockMvc.perform(patch(BASE_URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        verifyNoInteractions(updateProductUseCase);
    }

    @Test
    @DisplayName("Debe retornar HTTP 409 cuando el SKU está duplicado")
    void shouldRejectDuplicatedSkuDuringUpdate() throws Exception {

        when(updateProductUseCase.execute(any(UpdateProductCommand.class)))
                .thenThrow(new ConflictException(
                        "Ya existe un producto con el SKU indicado."
                ));

        mockMvc.perform(patch(BASE_URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"sku": "TEC-002"}
                            """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    @DisplayName("Debe desactivar un producto y retornar HTTP 204")
    void shouldDeactivateProduct() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(deactivateProductUseCase).execute(1L, 5L);
    }

    @Test
    @DisplayName("Debe retornar HTTP 404 al desactivar un producto inexistente")
    void shouldReturnNotFoundWhenDeactivatingMissingProduct()
            throws Exception {

        org.mockito.Mockito.doThrow(
                new ResourceNotFoundException(
                        "El producto no está disponible."
                )
        ).when(deactivateProductUseCase).execute(99L, 5L);

        mockMvc.perform(delete(BASE_URL + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }



}
