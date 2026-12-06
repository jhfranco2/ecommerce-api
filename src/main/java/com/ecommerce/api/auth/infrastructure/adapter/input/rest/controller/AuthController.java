
package com.ecommerce.api.auth.infrastructure.adapter.input.rest.controller;

import com.ecommerce.api.auth.application.port.input.RegisterCustomerUseCase;
import com.ecommerce.api.auth.infrastructure.adapter.input.rest.mapper.AuthRestMapper;
import com.ecommerce.api.auth.infrastructure.adapter.input.rest.request.RegisterCustomerRequest;
import com.ecommerce.api.shared.infrastructure.response.ErrorResponse;
import com.ecommerce.api.user.application.dto.UserResult;
import com.ecommerce.api.user.infrastructure.adapter.input.rest.mapper.UserRestMapper;
import com.ecommerce.api.user.infrastructure.adapter.input.rest.response.UserResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ecommerce.api.auth.application.dto.TokenResult;
import com.ecommerce.api.auth.application.port.input.LoginUseCase;
import com.ecommerce.api.auth.infrastructure.adapter.input.rest.request.LoginRequest;
import com.ecommerce.api.auth.infrastructure.adapter.input.rest.response.TokenResponse;

import io.swagger.v3.oas.annotations.headers.Header;

import org.springframework.http.CacheControl;

/**
 * Expone las operaciones públicas de registro
 * y autenticación de usuarios.
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(
        name = "Autenticación",
        description = "Registro e inicio de sesión de usuarios."
)
public class AuthController {

    private final RegisterCustomerUseCase registerCustomerUseCase;
    private final AuthRestMapper authMapper;
    private final UserRestMapper userMapper;
    private final LoginUseCase loginUseCase;

    /**
     * Registra una nueva cuenta de cliente.
     *
     * @param request datos de registro
     * @return información pública de la cuenta creada
     */
    @PostMapping(
            value = "/register",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "registerCustomer",
            summary = "Registrar una cuenta de cliente",
            description = """
                    Crea una cuenta activa con rol CUSTOMER.
                    El correo electrónico debe ser único.
                    La contraseña se almacena mediante un hash seguro.
                    """,
            security = {}
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Cuenta creada correctamente.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = UserResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos de registro inválidos.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "El correo electrónico ya está registrado.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            )
    })
    public ResponseEntity<UserResponse> registerCustomer(
            @Valid @RequestBody RegisterCustomerRequest request
    ) {

        UserResult result = registerCustomerUseCase.execute(
                authMapper.toCommand(request)
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(userMapper.toResponse(result));
    }


    @PostMapping(
            value = "/login",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            operationId = "login",
            summary = "Iniciar sesión",
            description = """
                Autentica una cuenta activa mediante correo y contraseña.
                Retorna un token de acceso para consumir
                las operaciones protegidas de la API.
                """,
            security = {}
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Autenticación exitosa.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = TokenResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos de autenticación inválidos.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Credenciales incorrectas.",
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
            )
    })
    public ResponseEntity<TokenResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {

        TokenResult result = loginUseCase.execute(
                authMapper.toCommand(request)
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("Pragma", "no-cache")
                .body(authMapper.toResponse(result));
    }

}
