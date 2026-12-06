package com.ecommerce.api.audit.infrastructure.adapter.input.rest.controller;

import com.ecommerce.api.audit.application.dto.AuditQuery;
import com.ecommerce.api.audit.application.port.input.ListAuditEventsUseCase;
import com.ecommerce.api.audit.infrastructure.adapter.input.rest.response.AuditEventResponse;
import com.ecommerce.api.shared.infrastructure.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Expone la consulta del historial exclusivamente a administradores. */
@RestController
@RequestMapping("/api/v1/audit-events")
@Tag(name = "Auditoría")
@SecurityRequirement(name = "bearerAuth")
public class AuditController {
    private final ListAuditEventsUseCase useCase;

    public AuditController(ListAuditEventsUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(operationId = "listAuditEvents", summary = "Consultar eventos de auditoría",
            description = "Requiere el rol ADMIN. Orden descendente por fecha e identificador.")
    public PageResponse<AuditEventResponse> listAuditEvents(
            @Parameter(description = "Nombre de la entidad afectada")
            @RequestParam(name = "entityName", required = false) String entityName,
            @Parameter(description = "Identificador del registro afectado")
            @RequestParam(name = "entityId", required = false) Long entityId,
            @Parameter(description = "Identificador de la cuenta responsable")
            @RequestParam(name = "userId", required = false) Long userId,
            @Parameter(description = "Número de página, empezando por cero")
            @RequestParam(name = "page", defaultValue = "0") int page,
            @Parameter(description = "Cantidad por página, entre 1 y 100")
            @RequestParam(name = "size", defaultValue = "20") int size) {
        var result = useCase.execute(new AuditQuery(entityName, entityId, userId, page, size));
        return new PageResponse<>(result.items().stream().map(AuditEventResponse::from).toList(),
                result.page(), result.size(), result.totalElements());
    }
}
