
package com.ecommerce.api.promotion.infrastructure.adapter.input.rest.controller;

import com.ecommerce.api.promotion.application.dto.PromotionPage;
import com.ecommerce.api.promotion.application.port.input.PromotionUseCase;
import com.ecommerce.api.promotion.domain.model.PromotionWindow;
import com.ecommerce.api.promotion.infrastructure.adapter.input.rest.mapper.PromotionRestMapper;
import com.ecommerce.api.promotion.infrastructure.adapter.input.rest.request.PromotionRequest;
import com.ecommerce.api.promotion.infrastructure.adapter.input.rest.response.PromotionResponse;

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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

/**
 * Expone las operaciones administrativas
 * de ventanas promocionales.
 */
@RestController
@RequestMapping("/api/v1/promotion-windows")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "Promociones",
        description = "Configuración de periodos y descuentos comerciales."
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
        )
})
public class PromotionController {

    private final PromotionUseCase useCase;
    private final PromotionRestMapper mapper;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            operationId = "listPromotionWindows",
            summary = "Listar ventanas promocionales",
            description = """
                    Retorna las ventanas promocionales ordenadas
                    por fecha de inicio e identificador descendentes.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Consulta completada correctamente.",
            useReturnTypeSchema = true
    )
    public ResponseEntity<PageResponse<PromotionResponse>>
    listPromotionWindows(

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

        PromotionPage result = useCase.listPromotions(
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
            value = "/{promotionWindowId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "getPromotionWindow",
            summary = "Consultar una ventana promocional"
    )
    @ApiResponse(
            responseCode = "200",
            description = "Promoción consultada correctamente.",
            useReturnTypeSchema = true
    )
    @ApiResponse(
            responseCode = "404",
            description = "Ventana promocional no encontrada.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    public ResponseEntity<PromotionResponse> getPromotionWindow(

            @Parameter(
                    description = "Identificador de la promoción.",
                    schema = @Schema(minimum = "1"),
                    example = "1"
            )
            @PathVariable("promotionWindowId")
            Long promotionWindowId
    ) {

        return ResponseEntity.ok(
                mapper.toResponse(
                        useCase.getPromotion(promotionWindowId)
                )
        );
    }

    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "createPromotionWindow",
            summary = "Crear una ventana promocional",
            description = """
                    El inicio es inclusivo y el fin exclusivo.
                    El fin debe ser posterior al inicio.
                    No permite ventanas superpuestas.
                    Cada descuento base más el adicional
                    puede sumar como máximo el 100 %.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = PromotionRequest.class
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "201",
            description = "Promoción creada correctamente.",
            useReturnTypeSchema = true,
            headers = @Header(
                    name = "Location",
                    description = "Ruta de consulta de la promoción creada.",
                    schema = @Schema(type = "string")
            )
    )
    @ApiResponse(
            responseCode = "409",
            description = "La ventana se superpone con otra promoción.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    public ResponseEntity<PromotionResponse> createPromotionWindow(

            @RequestBody JsonNode body,

            @Parameter(hidden = true)
            @AuthenticationPrincipal Jwt jwt
    ) {

        PromotionRequest request = PromotionRequest.from(body);

        PromotionWindow saved = useCase.createPromotion(
                mapper.toCommand(
                        request,
                        extractActorId(jwt)
                )
        );

        URI location = URI.create(
                "/api/v1/promotion-windows/"
                        + saved.promotionWindowId()
        );

        return ResponseEntity.created(location)
                .body(mapper.toResponse(saved));
    }

    @PutMapping(
            value = "/{promotionWindowId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "replacePromotionWindow",
            summary = "Reemplazar la configuración de una promoción",
            description = """
                    Reemplaza todos los parámetros de la ventana.
                    Las órdenes registradas conservan sus descuentos
                    y precios históricos.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = PromotionRequest.class
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "200",
            description = "Promoción actualizada correctamente.",
            useReturnTypeSchema = true
    )
    @ApiResponse(
            responseCode = "404",
            description = "Ventana promocional no encontrada.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "409",
            description = "La ventana se superpone con otra promoción.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    public ResponseEntity<PromotionResponse> replacePromotionWindow(

            @Parameter(
                    description = "Identificador de la promoción.",
                    schema = @Schema(minimum = "1")
            )
            @PathVariable("promotionWindowId")
            Long promotionWindowId,

            @RequestBody JsonNode body,

            @Parameter(hidden = true)
            @AuthenticationPrincipal Jwt jwt
    ) {

        PromotionRequest request = PromotionRequest.from(body);

        PromotionWindow updated = useCase.replacePromotion(
                promotionWindowId,
                mapper.toCommand(
                        request,
                        extractActorId(jwt)
                )
        );

        return ResponseEntity.ok(
                mapper.toResponse(updated)
        );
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
