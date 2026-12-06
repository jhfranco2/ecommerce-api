
package com.ecommerce.api.shared.infrastructure.security;

import com.ecommerce.api.shared.infrastructure.response.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Unifica las respuestas de autenticación
 * y autorización generadas por Spring Security.
 */
public class SecurityErrorHandler implements
        AuthenticationEntryPoint,
        AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public SecurityErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {

        response.setHeader("WWW-Authenticate", "Bearer");

        writeResponse(
                request,
                response,
                401,
                "Unauthorized",
                "UNAUTHORIZED",
                "Se requiere una autenticación válida."
        );
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception
    ) throws IOException {

        writeResponse(
                request,
                response,
                403,
                "Forbidden",
                "FORBIDDEN",
                "No tiene permisos para realizar esta operación."
        );
    }

    private void writeResponse(
            HttpServletRequest request,
            HttpServletResponse response,
            int status,
            String title,
            String code,
            String detail
    ) throws IOException {

        if (response.isCommitted()) {
            return;
        }

        ErrorResponse error = new ErrorResponse(
                "about:blank",
                title,
                status,
                detail,
                request.getRequestURI(),
                code,
                List.of()
        );

        response.setStatus(status);
        response.setContentType(
                MediaType.APPLICATION_PROBLEM_JSON_VALUE
        );

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        objectMapper.writeValue(
                response.getOutputStream(),
                error
        );
    }
}
