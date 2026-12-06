
package com.ecommerce.api.order.infrastructure.adapter.input.rest.controller;

import com.ecommerce.api.order.application.port.input.OrderUseCase;
import com.ecommerce.api.order.domain.model.Order;
import com.ecommerce.api.order.infrastructure.adapter.input.rest.mapper.OrderRestMapper;
import com.ecommerce.api.order.infrastructure.adapter.input.rest.request.OrderRequest;
import com.ecommerce.api.order.infrastructure.adapter.input.rest.response.OrderResponse;
import com.ecommerce.api.order.infrastructure.adapter.input.rest.response.OrderSummaryResponse;

import com.ecommerce.api.shared.domain.exception.UnauthorizedException;
import com.ecommerce.api.shared.infrastructure.response.ErrorResponse;
import com.ecommerce.api.shared.infrastructure.response.PageResponse;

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

import lombok.RequiredArgsConstructor;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

/**
 * Expone las operaciones de registro y consulta de órdenes.
 */
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "Órdenes",
        description = "Registro de compras y consulta del historial."
)
@ApiResponses({
        @ApiResponse(
                responseCode = "400",
                description = "Datos de solicitud inválidos.",
                content = @Content(
                        mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                        schema = @Schema(implementation = ErrorResponse.class)
                )
        ),
        @ApiResponse(
                responseCode = "401",
                description = "Credenciales ausentes o inválidas.",
                headers = @Header(
                        name = "WWW-Authenticate",
                        schema = @Schema(type = "string")
                ),
                content = @Content(
                        mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                        schema = @Schema(implementation = ErrorResponse.class)
                )
        )
})
public class OrderController {

    private final OrderUseCase useCase;
    private final OrderRestMapper mapper;

    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "createOrder",
            summary = "Registrar una orden",
            description = """
                    Registra una compra normal o aleatoria.
                    El comprador se obtiene del token autenticado.
                    Los precios, fechas y descuentos son determinados
                    por el servidor.

                    La orden, sus líneas y movimientos de inventario
                    se registran dentro de una misma transacción.

                    Una solicitud repetida puede generar otra compra.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = OrderRequest.class
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "201",
            description = "Orden registrada correctamente.",
            useReturnTypeSchema = true,
            headers = @Header(
                    name = "Location",
                    description = "Ruta de consulta de la orden creada.",
                    schema = @Schema(type = "string")
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "Producto no encontrado.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "409",
            description = "Producto inactivo o existencias insuficientes.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    public ResponseEntity<OrderResponse> createOrder(

            @RequestBody JsonNode body,

            @Parameter(hidden = true)
            Authentication authentication
    ) {

        Long userId = extractUserId(authentication);

        OrderRequest request = OrderRequest.from(body);

        Order saved = useCase.createOrder(
                request.toCommand(userId)
        );

        URI location = URI.create(
                "/api/v1/orders/" + saved.summary().orderId()
        );

        return ResponseEntity.created(location)
                .body(mapper.toResponse(saved));
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "listOrders",
            summary = "Consultar el historial de órdenes",
            description = """
                    Los clientes consultan únicamente sus compras.
                    Los administradores pueden consultar todas las órdenes.
                    Orden descendente por fecha e identificador.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Consulta completada correctamente.",
            useReturnTypeSchema = true
    )
    public ResponseEntity<PageResponse<OrderSummaryResponse>>
    listOrders(

            @Parameter(
                    description = "Número de página.",
                    schema = @Schema(minimum = "0")
            )
            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @Parameter(
                    description = "Cantidad de registros por página.",
                    schema = @Schema(minimum = "1", maximum = "100")
            )
            @RequestParam(name = "size", defaultValue = "20")
            int size,

            @Parameter(hidden = true)
            Authentication authentication
    ) {

        Long userId = extractUserId(authentication);

        var result = useCase.listOrders(
                userId,
                isAdministrator(authentication),
                page,
                size
        );

        var items = result.items()
                .stream()
                .map(mapper::toResponse)
                .toList();

        return ResponseEntity.ok(
                new PageResponse<>(
                        items,
                        result.page(),
                        result.size(),
                        result.totalElements()
                )
        );
    }

    @GetMapping(
            value = "/{orderId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "getOrder",
            summary = "Consultar el detalle de una orden",
            description = """
                    Retorna los productos, precios y descuentos históricos.
                    Disponible para el comprador y los administradores.
                    Las órdenes ajenas a un cliente retornan HTTP 404.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Orden consultada correctamente.",
            useReturnTypeSchema = true
    )
    @ApiResponse(
            responseCode = "404",
            description = "Orden no encontrada o no disponible.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    public ResponseEntity<OrderResponse> getOrder(

            @Parameter(
                    description = "Identificador de la orden.",
                    schema = @Schema(minimum = "1")
            )
            @PathVariable("orderId") Long orderId,

            @Parameter(hidden = true)
            Authentication authentication
    ) {

        Long userId = extractUserId(authentication);

        return ResponseEntity.ok(
                mapper.toResponse(
                        useCase.getOrder(
                                orderId,
                                userId,
                                isAdministrator(authentication)
                        )
                )
        );
    }

    private boolean isAdministrator(
            Authentication authentication
    ) {

        return authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        "ROLE_ADMIN".equals(authority.getAuthority())
                );
    }

    private Long extractUserId(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Jwt jwt)) {

            throw new UnauthorizedException(
                    "Se requiere una autenticación válida."
            );
        }

        try {

            long userId = Long.parseLong(jwt.getSubject());

            if (userId <= 0) {
                throw new NumberFormatException();
            }

            return userId;

        } catch (NumberFormatException exception) {

            throw new UnauthorizedException(
                    "El identificador del usuario autenticado es inválido."
            );
        }
    }
}
