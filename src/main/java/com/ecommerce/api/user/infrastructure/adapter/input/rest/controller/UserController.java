
package com.ecommerce.api.user.infrastructure.adapter.input.rest.controller;

import com.ecommerce.api.shared.domain.exception.UnauthorizedException;
import com.ecommerce.api.shared.infrastructure.response.ErrorResponse;
import com.ecommerce.api.shared.infrastructure.response.PageResponse;

import com.ecommerce.api.user.application.dto.UpdateUserCommand;
import com.ecommerce.api.user.application.dto.UserPage;
import com.ecommerce.api.user.application.dto.UserResult;
import com.ecommerce.api.user.application.port.input.UserManagementUseCase;
import com.ecommerce.api.user.infrastructure.adapter.input.rest.mapper.UserRestMapper;
import com.ecommerce.api.user.infrastructure.adapter.input.rest.request.UpdateUserRequest;
import com.ecommerce.api.user.infrastructure.adapter.input.rest.response.UserResponse;

import com.fasterxml.jackson.databind.JsonNode;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

import lombok.RequiredArgsConstructor;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Expone las operaciones de consulta y administración
 * de cuentas de usuario.
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(
        name = "Usuarios",
        description = "Consulta y administración de cuentas."
)
@SecurityRequirement(name = "bearerAuth")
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
public class UserController {

    private final UserManagementUseCase useCase;
    private final UserRestMapper mapper;
    private final Validator validator;

    @GetMapping(
            value = "/me",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("isAuthenticated()")
    @Operation(
            operationId = "getCurrentUser",
            summary = "Consultar el perfil propio",
            description = """
                    Retorna la información pública
                    de la cuenta autenticada.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Perfil consultado correctamente.",
            content = @Content(
                    schema = @Schema(
                            implementation = UserResponse.class
                    )
            )
    )
    public ResponseEntity<UserResponse> getCurrentUser(

            @Parameter(hidden = true)
            @AuthenticationPrincipal Jwt jwt
    ) {

        UserResult result = useCase.getCurrentUser(
                extractActorId(jwt)
        );

        return ResponseEntity.ok(
                mapper.toResponse(result)
        );
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            operationId = "listUsers",
            summary = "Listar cuentas de usuario",
            description = """
                    Consulta las cuentas activas e inactivas.
                    Los resultados se ordenan por identificador ascendente.
                    Requiere el rol ADMIN.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Consulta completada correctamente.",
            useReturnTypeSchema = true
    )
    @ApiResponse(
            responseCode = "400",
            description = "Parámetros de paginación inválidos.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "403",
            description = "Permisos insuficientes.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    public ResponseEntity<PageResponse<UserResponse>> listUsers(

            @Parameter(
                    description = "Número de página, empezando por cero.",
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

        UserPage result = useCase.listUsers(page, size);

        List<UserResponse> items = result.items()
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
            value = "/{userId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            operationId = "getUser",
            summary = "Consultar una cuenta",
            description = "Consulta una cuenta mediante su identificador."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Cuenta consultada correctamente.",
            useReturnTypeSchema = true
    )
    @ApiResponse(
            responseCode = "400",
            description = "Identificador inválido.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "403",
            description = "Permisos insuficientes.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "Usuario no encontrado.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    public ResponseEntity<UserResponse> getUser(

            @Parameter(
                    description = "Identificador del usuario.",
                    example = "1",
                    schema = @Schema(minimum = "1")
            )
            @PathVariable("userId") Long userId
    ) {

        return ResponseEntity.ok(
                mapper.toResponse(useCase.getUser(userId))
        );
    }

    @PatchMapping(
            value = "/{userId}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            operationId = "updateUser",
            summary = "Actualizar una cuenta",
            description = """
                    Modifica exclusivamente los campos enviados.
                    El correo electrónico debe permanecer único.
                    Debe conservarse al menos un administrador activo.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = UpdateUserRequest.class
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "200",
            description = "Cuenta actualizada correctamente.",
            useReturnTypeSchema = true
    )
    @ApiResponse(
            responseCode = "400",
            description = "Datos de actualización inválidos.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "403",
            description = "Permisos insuficientes.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "Usuario no encontrado.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "409",
            description = "Correo duplicado o conflicto administrativo.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    public ResponseEntity<UserResponse> updateUser(

            @Parameter(
                    description = "Identificador del usuario.",
                    example = "2",
                    schema = @Schema(minimum = "1")
            )
            @PathVariable("userId") Long userId,

            @RequestBody JsonNode body,

            @Parameter(hidden = true)
            @AuthenticationPrincipal Jwt jwt
    ) {

        Long actorId = extractActorId(jwt);

        UpdateUserRequest request =
                UpdateUserRequest.from(body);

        var violations = validator.validate(request);

        if (!violations.isEmpty()) {

            throw new ConstraintViolationException(violations);
        }

        UpdateUserCommand command = mapper.toUpdateCommand(
                request,
                userId,
                actorId
        );

        UserResult result = useCase.updateUser(command);

        return ResponseEntity.ok(
                mapper.toResponse(result)
        );
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            operationId = "deactivateUser",
            summary = "Desactivar una cuenta",
            description = """
                    Desactiva la cuenta sin eliminar su historial.
                    Una cuenta previamente desactivada retorna HTTP 204.
                    No permite desactivar el último administrador activo.
                    """
    )
    @ApiResponse(
            responseCode = "204",
            description = "Operación completada sin cuerpo de respuesta.",
            content = @Content
    )
    @ApiResponse(
            responseCode = "400",
            description = "Identificador inválido.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "403",
            description = "Permisos insuficientes.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "Usuario no encontrado.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "409",
            description = "No se puede desactivar el último administrador.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    public ResponseEntity<Void> deactivateUser(

            @Parameter(
                    description = "Identificador del usuario.",
                    example = "2",
                    schema = @Schema(minimum = "1")
            )
            @PathVariable("userId") Long userId,

            @Parameter(hidden = true)
            @AuthenticationPrincipal Jwt jwt
    ) {

        useCase.deactivateUser(
                userId,
                extractActorId(jwt)
        );

        return ResponseEntity.noContent().build();
    }

    /**
     * Obtiene el identificador del usuario autenticado.
     */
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
