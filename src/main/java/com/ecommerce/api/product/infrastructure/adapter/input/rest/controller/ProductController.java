
package com.ecommerce.api.product.infrastructure.adapter.input.rest.controller;

import com.ecommerce.api.product.application.dto.CreateProductCommand;
import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.product.application.dto.ProductSearchQuery;
import com.ecommerce.api.product.application.port.input.CreateProductUseCase;
import com.ecommerce.api.product.application.port.input.GetProductUseCase;
import com.ecommerce.api.product.application.port.input.ListProductsUseCase;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.mapper.ProductRestMapper;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.request.CreateProductRequest;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.response.ProductResponse;
import com.ecommerce.api.shared.infrastructure.response.ErrorResponse;
import com.ecommerce.api.shared.infrastructure.response.PageResponse;
import com.ecommerce.api.product.application.dto.UpdateProductCommand;
import com.ecommerce.api.product.application.port.input.UpdateProductUseCase;
import com.ecommerce.api.product.application.port.input.DeactivateProductUseCase;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.request.UpdateProductRequest;

import com.fasterxml.jackson.databind.JsonNode;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

/**
 * Expone las operaciones REST para la administración
 * y consulta del catálogo comercial de productos.
 */
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(
        name = "Productos",
        description = "Administración y consulta del catálogo comercial."
)
@SecurityRequirement(name = "bearerAuth")
public class ProductController {

    private final CreateProductUseCase createProductUseCase;
    private final ProductRestMapper mapper;
    private final GetProductUseCase getProductUseCase;
    private final ListProductsUseCase listProductsUseCase;
    private final UpdateProductUseCase updateProductUseCase;
    private final DeactivateProductUseCase deactivateProductUseCase;

    /**
     * Registra un producto en el catálogo comercial.
     */
    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            operationId = "createProduct",
            summary = "Crear un producto",
            description = """
                    Registra un producto activo con inventario inicial
                    en cero. El SKU debe ser único.

                    Requiere el rol ADMIN.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Producto creado correctamente.",
                    headers = @Header(
                            name = "Location",
                            description = "Ruta de consulta del producto creado.",
                            schema = @Schema(type = "string")
                    ),
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ProductResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos de entrada inválidos.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Credenciales ausentes o inválidas.",
                    headers = @Header(
                            name = "WWW-Authenticate",
                            description = "Desafío de autenticación Bearer.",
                            schema = @Schema(type = "string")
                    ),
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Permisos insuficientes.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "El SKU indicado ya está registrado.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            )
    })
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody CreateProductRequest request,

            @Parameter(hidden = true)
            @AuthenticationPrincipal Jwt jwt
    ) {

        Long actorId = extractActorId(jwt);

        CreateProductCommand command =
                mapper.toCommand(request, actorId);

        Product product =
                createProductUseCase.execute(command);

        ProductResponse response =
                mapper.toResponse(product, 0);

        URI location = URI.create(
                "/api/v1/products/" + product.productId()
        );

        return ResponseEntity
                .created(location)
                .body(response);
    }

    /**
     * Consulta un producto mediante su identificador.
     */
    @GetMapping(
            value = "/{productId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("isAuthenticated()")
    @Operation(
            operationId = "getProduct",
            summary = "Consultar un producto",
            description = """
                    Consulta la información comercial y las existencias
                    disponibles de un producto.

                    Los productos inactivos únicamente pueden ser
                    consultados por usuarios administradores.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Producto consultado correctamente.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ProductResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Identificador del producto inválido.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Credenciales ausentes o inválidas.",
                    headers = @Header(
                            name = "WWW-Authenticate",
                            description = "Desafío de autenticación Bearer.",
                            schema = @Schema(type = "string")
                    ),
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "El producto no está disponible.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            )
    })
    public ResponseEntity<ProductResponse> getProduct(

            @Parameter(
                    description = "Identificador único del producto.",
                    example = "1",
                    schema = @Schema(minimum = "1")
            )
            @PathVariable("productId")
            Long productId,

            @Parameter(hidden = true)
            Authentication authentication
    ) {

        boolean administrator = isAdministrator(authentication);

        ProductResult result = getProductUseCase.execute(
                productId,
                administrator
        );

        ProductResponse response = mapper.toResponse(
                result.product(),
                result.availableStock()
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Consulta el catálogo comercial mediante filtros
     * opcionales y parámetros de paginación.
     */
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("isAuthenticated()")
    @Operation(
            operationId = "listProducts",
            summary = "Buscar productos",
            description = """
                    Consulta el catálogo mediante filtros combinables.

                    Los resultados se ordenan por nombre e identificador
                    de manera ascendente.

                    Únicamente los administradores pueden incluir
                    productos inactivos.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Consulta completada correctamente.",
                    useReturnTypeSchema = true
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Criterios de búsqueda inválidos.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Credenciales ausentes o inválidas.",
                    headers = @Header(
                            name = "WWW-Authenticate",
                            description = "Desafío de autenticación Bearer.",
                            schema = @Schema(type = "string")
                    ),
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Permisos insuficientes para incluir inactivos.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            )
    })
    public ResponseEntity<PageResponse<ProductResponse>> listProducts(

            @Parameter(
                    description = "Código comercial exacto.",
                    schema = @Schema(minLength = 1, maxLength = 64)
            )
            @RequestParam(name = "sku", required = false)
            String sku,

            @Parameter(
                    description = "Coincidencia parcial del nombre.",
                    schema = @Schema(minLength = 1, maxLength = 150)
            )
            @RequestParam(name = "name", required = false)
            String name,

            @Parameter(
                    description = "Precio mínimo inclusivo.",
                    schema = @Schema(
                            minimum = "0",
                            maximum = "999999999999.99",
                            multipleOf = 0.01
                    )
            )
            @RequestParam(name = "minPrice", required = false)
            BigDecimal minPrice,

            @Parameter(
                    description = "Precio máximo inclusivo.",
                    schema = @Schema(
                            minimum = "0",
                            maximum = "999999999999.99",
                            multipleOf = 0.01
                    )
            )
            @RequestParam(name = "maxPrice", required = false)
            BigDecimal maxPrice,

            @Parameter(
                    description = "Limita los resultados a productos con existencias."
            )
            @RequestParam(name = "inStock", required = false)
            Boolean inStock,

            @Parameter(
                    description = "Incluye productos inactivos. Requiere el rol ADMIN."
            )
            @RequestParam(
                    name = "includeInactive",
                    defaultValue = "false"
            )
            boolean includeInactive,

            @Parameter(
                    description = "Número de página, comenzando desde cero.",
                    schema = @Schema(
                            minimum = "0",
                            defaultValue = "0"
                    )
            )
            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @Parameter(
                    description = "Cantidad máxima de productos por página.",
                    schema = @Schema(
                            minimum = "1",
                            maximum = "100",
                            defaultValue = "20"
                    )
            )
            @RequestParam(name = "size", defaultValue = "20")
            int size,

            @Parameter(hidden = true)
            Authentication authentication
    ) {

        boolean administrator = isAdministrator(authentication);

        ProductSearchQuery query = new ProductSearchQuery(
                sku,
                name,
                minPrice,
                maxPrice,
                inStock,
                includeInactive,
                page,
                size
        );

        ProductPage result = listProductsUseCase.execute(
                query,
                administrator
        );

        List<ProductResponse> products = result.items()
                .stream()
                .map(item -> mapper.toResponse(
                        item.product(),
                        item.availableStock()
                ))
                .toList();

        PageResponse<ProductResponse> response = new PageResponse<>(
                products,
                result.page(),
                result.size(),
                result.totalElements()
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Determina si el usuario autenticado cuenta
     * con permisos de administrador.
     *
     * @param authentication contexto de autenticación
     * @return true si el usuario posee el rol ADMIN
     */
    private boolean isAdministrator(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Jwt jwt)) {

            throw new InsufficientAuthenticationException(
                    "Se requiere un usuario autenticado."
            );
        }

        extractActorId(jwt);

        return authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        "ROLE_ADMIN".equals(authority.getAuthority())
                );
    }

    /**
     * Obtiene el identificador del usuario responsable
     * a partir del token de autenticación validado.
     *
     * @param jwt token del usuario autenticado
     * @return identificador del usuario
     */
    private Long extractActorId(Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {

            throw new InsufficientAuthenticationException(
                    "Se requiere un usuario autenticado."
            );
        }

        try {

            long actorId = Long.parseLong(jwt.getSubject());

            if (actorId <= 0) {

                throw new BadCredentialsException(
                        "El identificador del usuario es inválido."
                );
            }

            return actorId;

        } catch (NumberFormatException exception) {

            throw new BadCredentialsException(
                    "El identificador del usuario es inválido.",
                    exception
            );
        }


    }


    @PatchMapping(
            value = "/{productId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            operationId = "updateProduct",
            summary = "Actualizar un producto",
            description = """
                Modifica únicamente los campos enviados.

                La descripción admite null para eliminar su contenido.
                El SKU debe ser único.

                Requiere el rol ADMIN.
                """,
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = UpdateProductRequest.class
                            )
                    )
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Producto actualizado correctamente.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ProductResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos de actualización inválidos.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Usuario no autenticado.",
                    headers = @Header(
                            name = "WWW-Authenticate",
                            schema = @Schema(type = "string")
                    ),
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Permisos insuficientes.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Producto no encontrado.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "El SKU indicado ya está registrado.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    public ResponseEntity<ProductResponse> updateProduct(

            @Parameter(
                    description = "Identificador único del producto.",
                    example = "1",
                    schema = @Schema(minimum = "1")
            )
            @PathVariable("productId") Long productId,

            @RequestBody JsonNode body,

            @Parameter(hidden = true)
            @AuthenticationPrincipal Jwt jwt
    ) {

        Long actorId = extractActorId(jwt);

        UpdateProductRequest request =
                UpdateProductRequest.from(body);

        UpdateProductCommand command = mapper.toUpdateCommand(
                request,
                productId,
                actorId
        );

        ProductResult result =
                updateProductUseCase.execute(command);

        ProductResponse response = mapper.toResponse(
                result.product(),
                result.availableStock()
        );

        return ResponseEntity.ok(response);
    }


    @DeleteMapping("/{productId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            operationId = "deactivateProduct",
            summary = "Retirar un producto del catálogo",
            description = """
                Aplica la desactivación lógica del producto.

                Conserva el inventario y el historial comercial.
                Si el producto ya está inactivo, retorna HTTP 204.

                Requiere el rol ADMIN.
                """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Operación completada sin cuerpo de respuesta.",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Identificador del producto inválido.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Usuario no autenticado.",
                    headers = @Header(
                            name = "WWW-Authenticate",
                            schema = @Schema(type = "string")
                    ),
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Permisos insuficientes.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Producto no encontrado.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    public ResponseEntity<Void> deactivateProduct(

            @Parameter(
                    description = "Identificador único del producto.",
                    example = "1",
                    schema = @Schema(minimum = "1")
            )
            @PathVariable("productId") Long productId,

            @Parameter(hidden = true)
            @AuthenticationPrincipal Jwt jwt
    ) {

        Long actorId = extractActorId(jwt);

        deactivateProductUseCase.execute(
                productId,
                actorId
        );

        return ResponseEntity.noContent().build();
    }

}
