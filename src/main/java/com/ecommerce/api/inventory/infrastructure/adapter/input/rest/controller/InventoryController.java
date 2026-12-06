
package com.ecommerce.api.inventory.infrastructure.adapter.input.rest.controller;

import com.ecommerce.api.inventory.application.dto.MovementPage;
import com.ecommerce.api.inventory.application.port.input.InventoryUseCase;
import com.ecommerce.api.inventory.infrastructure.adapter.input.rest.mapper.InventoryRestMapper;
import com.ecommerce.api.inventory.infrastructure.adapter.input.rest.request.CreateMovementRequest;
import com.ecommerce.api.inventory.infrastructure.adapter.input.rest.response.InventoryResponse;
import com.ecommerce.api.inventory.infrastructure.adapter.input.rest.response.MovementResponse;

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

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Expone las operaciones administrativas de inventario.
 */
@RestController
@RequestMapping("/api/v1/products/{productId}/inventory")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "Inventario",
        description = "Administración de existencias y movimientos."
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
                description = "Inventario no encontrado.",
                content = @Content(
                        mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                        schema = @Schema(implementation = ErrorResponse.class)
                )
        )
})
public class InventoryController {

    private final InventoryUseCase useCase;
    private final InventoryRestMapper mapper;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "getInventory",
            summary = "Consultar el saldo de inventario",
            description = "Retorna las unidades disponibles del producto."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Inventario consultado correctamente.",
            useReturnTypeSchema = true
    )
    public ResponseEntity<InventoryResponse> getInventory(

            @Parameter(
                    description = "Identificador del producto.",
                    schema = @Schema(minimum = "1"),
                    example = "1"
            )
            @PathVariable("productId") Long productId
    ) {

        return ResponseEntity.ok(
                mapper.toResponse(
                        useCase.getInventory(productId)
                )
        );
    }

    @GetMapping(
            value = "/movements",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "listMovements",
            summary = "Consultar movimientos del producto",
            description = """
                    Retorna el historial paginado.
                    Orden descendente por fecha e identificador.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Movimientos consultados correctamente.",
            useReturnTypeSchema = true
    )
    public ResponseEntity<PageResponse<MovementResponse>> listMovements(

            @Parameter(
                    description = "Identificador del producto.",
                    schema = @Schema(minimum = "1")
            )
            @PathVariable("productId") Long productId,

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
            int size
    ) {

        MovementPage result = useCase.listMovements(
                productId,
                page,
                size
        );

        List<MovementResponse> items = result.items()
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

    @PostMapping(
            value = "/movements",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "createMovement",
            summary = "Registrar una entrada o un ajuste",
            description = """
                    Modifica el saldo y registra el movimiento
                    dentro de una misma transacción.

                    Las entradas requieren cantidades positivas.
                    Los ajustes admiten cantidades positivas o negativas.
                    Las ventas se generan únicamente mediante órdenes.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = CreateMovementRequest.class
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "201",
            description = "Movimiento registrado correctamente.",
            useReturnTypeSchema = true
    )
    @ApiResponse(
            responseCode = "409",
            description = "Saldo resultante fuera del rango permitido.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    public ResponseEntity<MovementResponse> createMovement(

            @Parameter(
                    description = "Identificador del producto.",
                    schema = @Schema(minimum = "1")
            )
            @PathVariable("productId") Long productId,

            @RequestBody JsonNode body,

            @Parameter(hidden = true)
            @AuthenticationPrincipal Jwt jwt
    ) {

        CreateMovementRequest request =
                CreateMovementRequest.from(body);

        var command = mapper.toCommand(
                request,
                productId,
                extractActorId(jwt)
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(mapper.toResponse(
                        useCase.createMovement(command)
                ));
    }

    private Long extractActorId(Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {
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
