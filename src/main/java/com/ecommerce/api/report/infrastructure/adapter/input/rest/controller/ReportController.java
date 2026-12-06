
package com.ecommerce.api.report.infrastructure.adapter.input.rest.controller;

import com.ecommerce.api.product.infrastructure.adapter.input.rest.mapper.ProductRestMapper;
import com.ecommerce.api.product.infrastructure.adapter.input.rest.response.ProductResponse;

import com.ecommerce.api.report.application.port.input.ReportUseCase;
import com.ecommerce.api.report.infrastructure.adapter.input.rest.mapper.ReportRestMapper;
import com.ecommerce.api.report.infrastructure.adapter.input.rest.response.CustomerFrequencyResponse;
import com.ecommerce.api.report.infrastructure.adapter.input.rest.response.ProductSalesResponse;

import com.ecommerce.api.shared.infrastructure.response.ErrorResponse;
import com.ecommerce.api.shared.infrastructure.response.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.ArraySchema;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Expone los reportes administrativos
 * del comercio electrónico.
 */
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "Reportes",
        description = "Consultas estadísticas y comerciales."
)
@ApiResponses({
        @ApiResponse(
                responseCode = "401",
                description = "Credenciales ausentes o inválidas.",
                headers = @Header(
                        name = "WWW-Authenticate",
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
        )
})
public class ReportController {

    private final ReportUseCase useCase;
    private final ReportRestMapper mapper;
    private final ProductRestMapper productMapper;

    @GetMapping(
            value = "/active-products",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "reportActiveProducts",
            summary = "Consultar productos activos",
            description = """
                    Retorna el catálogo de productos activos,
                    incluyendo aquellos sin existencias.

                    Los resultados se ordenan por nombre
                    e identificador ascendente.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Reporte consultado correctamente.",
            useReturnTypeSchema = true
    )
    @ApiResponse(
            responseCode = "400",
            description = "Parámetros de paginación inválidos.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(
                            implementation = ErrorResponse.class
                    )
            )
    )
    public ResponseEntity<PageResponse<ProductResponse>>
    reportActiveProducts(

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

        var result = useCase.activeProducts(page, size);

        List<ProductResponse> items = result.items()
                .stream()
                .map(item -> productMapper.toResponse(
                        item.product(),
                        item.availableStock()
                ))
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
            value = "/top-selling-products",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "reportTopSellingProducts",
            summary = "Consultar los cinco productos más vendidos",
            description = """
                    Suma las unidades vendidas de cada producto
                    durante todo el historial de compras.

                    Solo incluye productos con ventas registradas.
                    Los empates se resuelven por identificador ascendente.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Ranking consultado correctamente.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    array = @ArraySchema(
                            maxItems = 5,
                            schema = @Schema(
                                    implementation =
                                            ProductSalesResponse.class
                            )
                    )
            )
    )
    public ResponseEntity<List<ProductSalesResponse>>
    reportTopSellingProducts() {

        return ResponseEntity.ok(
                useCase.topSellingProducts()
                        .stream()
                        .map(mapper::toResponse)
                        .toList()
        );
    }

    @GetMapping(
            value = "/frequent-customers",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "reportFrequentCustomers",
            summary = "Consultar los cinco compradores más frecuentes",
            description = """
                    Cuenta las órdenes registradas por cada comprador.

                    El ranking es independiente del umbral
                    utilizado para otorgar descuentos por frecuencia.

                    Los empates se resuelven por identificador ascendente.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Ranking consultado correctamente.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    array = @ArraySchema(
                            maxItems = 5,
                            schema = @Schema(
                                    implementation =
                                            CustomerFrequencyResponse.class
                            )
                    )
            )
    )
    public ResponseEntity<List<CustomerFrequencyResponse>>
    reportFrequentCustomers() {

        return ResponseEntity.ok(
                useCase.frequentCustomers()
                        .stream()
                        .map(mapper::toResponse)
                        .toList()
        );
    }
}
