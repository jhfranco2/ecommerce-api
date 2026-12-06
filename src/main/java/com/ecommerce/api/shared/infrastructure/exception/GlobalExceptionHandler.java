
package com.ecommerce.api.shared.infrastructure.exception;

import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;
import com.ecommerce.api.shared.infrastructure.response.ErrorResponse;
import com.ecommerce.api.shared.infrastructure.response.FieldViolation;
import com.ecommerce.api.shared.domain.exception.ForbiddenException;
import com.ecommerce.api.shared.domain.exception.UnauthorizedException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.util.List;

/**
 * Centraliza la transformación de excepciones en respuestas HTTP.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            ResourceNotFoundException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.NOT_FOUND,
                "NotFound",
                exception.getCode(),
                exception.getMessage(),
                request,
                List.of()
        );
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorResponse> handleConflict(
            ConflictException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.CONFLICT,
                "Conflict",
                exception.getCode(),
                exception.getMessage(),
                request,
                List.of()
        );
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(
            BusinessException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "BadRequest",
                exception.getCode(),
                exception.getMessage(),
                request,
                List.of()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        List<FieldViolation> violations = exception
                .getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> new FieldViolation(
                        error.getField(),
                        error.getDefaultMessage()
                ))
                .toList();

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "BadRequest",
                "INVALID_REQUEST",
                "La solicitud contiene campos inválidos.",
                request,
                violations
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException exception,
            HttpServletRequest request
    ) {
        List<FieldViolation> violations = exception
                .getConstraintViolations()
                .stream()
                .map(violation -> new FieldViolation(
                        violation.getPropertyPath().toString(),
                        violation.getMessage()
                ))
                .toList();

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "BadRequest",
                "INVALID_REQUEST",
                "Los parámetros de la solicitud son inválidos.",
                request,
                violations
        );
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            HandlerMethodValidationException.class
    })
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
            Exception exception,
            HttpServletRequest request
    ) {
        HttpStatus status = HttpStatus.BAD_REQUEST;

        if (exception instanceof HandlerMethodValidationException validation
                && validation.isForReturnValue()) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }

        boolean serverError = status.is5xxServerError();

        return buildResponse(
                status,
                serverError ? "InternalServerError" : "BadRequest",
                serverError ? "INTERNAL_ERROR" : "INVALID_REQUEST",
                serverError
                        ? "Ocurrió un error interno."
                        : "El formato o los parámetros de la solicitud son inválidos.",
                request,
                List.of()
        );
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatus status,
            String title,
            String code,
            String detail,
            HttpServletRequest request,
            List<FieldViolation> violations
    ) {
        ErrorResponse response = new ErrorResponse(
                "about:blank",
                title,
                status.value(),
                detail,
                request.getRequestURI(),
                code,
                violations
        );

        return ResponseEntity
                .status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(response);
    }


    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorResponse> handleForbidden(
            ForbiddenException exception,
            HttpServletRequest request
    ) {

        ErrorResponse response = new ErrorResponse(
                "about:blank",
                "Forbidden",
                403,
                exception.getMessage(),
                request.getRequestURI(),
                exception.getCode(),
                java.util.List.of()
        );

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .contentType(
                        org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON
                )
                .body(response);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorized(
            UnauthorizedException exception,
            HttpServletRequest request
    ) {

        ErrorResponse response = new ErrorResponse(
                "about:blank",
                "Unauthorized",
                401,
                exception.getMessage(),
                request.getRequestURI(),
                exception.getCode(),
                java.util.List.of()
        );

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header("WWW-Authenticate", "Bearer")
                .contentType(
                        org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON
                )
                .body(response);
    }

}
