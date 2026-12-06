
package com.ecommerce.api.shared.infrastructure.exception;

import com.ecommerce.api.shared.infrastructure.response.ErrorResponse;
import com.ecommerce.api.shared.infrastructure.response.FieldViolation;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.NotBlank;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Verifica el tratamiento de errores de validación
 * y solicitudes HTTP inválidas.
 */
class GlobalExceptionHandlerValidationTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();

        request = new MockHttpServletRequest(
                "POST",
                "/api/v1/products"
        );
    }

    @Test
    @DisplayName("Debe retornar los campos que incumplen las validaciones")
    void shouldReturnFieldViolations() {

        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(
                        new Object(),
                        "product"
                );

        bindingResult.addError(
                new FieldError(
                        "product",
                        "name",
                        "El nombre es obligatorio."
                )
        );

        MethodArgumentNotValidException exception =
                mock(MethodArgumentNotValidException.class);

        when(exception.getBindingResult())
                .thenReturn(bindingResult);

        ResponseEntity<ErrorResponse> response =
                handler.handleValidation(exception, request);

        assertInvalidRequest(response);

        assertThat(response.getBody().violations())
                .hasSize(1);

        FieldViolation violation =
                response.getBody().violations().get(0);

        assertThat(violation.field())
                .isEqualTo("name");

        assertThat(violation.message())
                .isEqualTo("El nombre es obligatorio.");
    }

    @Test
    @DisplayName("Debe retornar las restricciones de parámetros incumplidas")
    void shouldHandleConstraintViolations() {

        try (ValidatorFactory factory =
                     Validation.buildDefaultValidatorFactory()) {

            var violations = factory.getValidator()
                    .validate(new ProductInput(""));

            assertThat(violations).hasSize(1);

            ConstraintViolationException exception =
                    new ConstraintViolationException(violations);

            ResponseEntity<ErrorResponse> response =
                    handler.handleConstraintViolation(
                            exception,
                            request
                    );

            assertInvalidRequest(response);

            assertThat(response.getBody().violations())
                    .containsExactly(
                            new FieldViolation(
                                    "name",
                                    "El nombre es obligatorio."
                            )
                    );
        }
    }

    @Test
    @DisplayName("Debe retornar 400 cuando el JSON es inválido")
    void shouldHandleMalformedJson() {

        HttpMessageNotReadableException exception =
                mock(HttpMessageNotReadableException.class);

        ResponseEntity<ErrorResponse> response =
                handler.handleInvalidRequest(
                        exception,
                        request
                );

        assertInvalidRequest(response);
    }

    @Test
    @DisplayName("Debe retornar 400 cuando un parámetro tiene un tipo incorrecto")
    void shouldHandleParameterTypeMismatch() {

        MethodArgumentTypeMismatchException exception =
                mock(MethodArgumentTypeMismatchException.class);

        ResponseEntity<ErrorResponse> response =
                handler.handleInvalidRequest(
                        exception,
                        request
                );

        assertInvalidRequest(response);
    }

    @Test
    @DisplayName("Debe retornar 400 cuando falta un parámetro obligatorio")
    void shouldHandleMissingParameter() {

        MissingServletRequestParameterException exception =
                new MissingServletRequestParameterException(
                        "productId",
                        "Long"
                );

        ResponseEntity<ErrorResponse> response =
                handler.handleInvalidRequest(
                        exception,
                        request
                );

        assertInvalidRequest(response);
    }

    @Test
    @DisplayName("Debe retornar 400 cuando los argumentos del método son inválidos")
    void shouldHandleInvalidMethodArguments() {

        HandlerMethodValidationException exception =
                mock(HandlerMethodValidationException.class);

        when(exception.isForReturnValue())
                .thenReturn(false);

        ResponseEntity<ErrorResponse> response =
                handler.handleInvalidRequest(
                        exception,
                        request
                );

        assertInvalidRequest(response);
    }

    @Test
    @DisplayName("Debe retornar 500 cuando el valor de retorno es inválido")
    void shouldHandleInvalidReturnValue() {

        HandlerMethodValidationException exception =
                mock(HandlerMethodValidationException.class);

        when(exception.isForReturnValue())
                .thenReturn(true);

        ResponseEntity<ErrorResponse> response =
                handler.handleInvalidRequest(
                        exception,
                        request
                );

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);

        assertThat(response.getBody()).isNotNull();

        assertThat(response.getBody().code())
                .isEqualTo("INTERNAL_ERROR");

        assertThat(response.getBody().title())
                .isEqualTo("InternalServerError");

        assertThat(response.getBody().detail())
                .isEqualTo("Ocurrió un error interno.");

        assertThat(response.getHeaders().getContentType())
                .isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
    }

    /**
     * Verifica las propiedades comunes de una solicitud inválida.
     */
    private void assertInvalidRequest(
            ResponseEntity<ErrorResponse> response
    ) {

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThat(response.getHeaders().getContentType())
                .isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);

        assertThat(response.getBody()).isNotNull();

        assertThat(response.getBody().status())
                .isEqualTo(400);

        assertThat(response.getBody().code())
                .isEqualTo("INVALID_REQUEST");

        assertThat(response.getBody().title())
                .isEqualTo("BadRequest");

        assertThat(response.getBody().type())
                .isEqualTo("about:blank");

        assertThat(response.getBody().instance())
                .isEqualTo("/api/v1/products");
    }

    /**
     * Modelo utilizado para comprobar las restricciones de validación.
     */
    private record ProductInput(

            @NotBlank(message = "El nombre es obligatorio.")
            String name

    ) {
    }
}
