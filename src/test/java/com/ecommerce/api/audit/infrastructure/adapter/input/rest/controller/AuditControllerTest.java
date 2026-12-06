package com.ecommerce.api.audit.infrastructure.adapter.input.rest.controller;

import com.ecommerce.api.audit.application.dto.AuditPage;
import com.ecommerce.api.audit.application.dto.AuditQuery;
import com.ecommerce.api.audit.application.port.input.ListAuditEventsUseCase;
import com.ecommerce.api.audit.domain.model.AuditEvent;
import com.ecommerce.api.shared.infrastructure.exception.GlobalExceptionHandler;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Comprueba el contrato HTTP sin iniciar el contexto de Spring ni MySQL. */
class AuditControllerTest {
    private ListAuditEventsUseCase useCase;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        useCase = mock(ListAuditEventsUseCase.class);
        var mapper = new ObjectMapper().registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mvc = MockMvcBuilders.standaloneSetup(new AuditController(useCase))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper)).build();
    }

    @Test
    @DisplayName("Debe retornar una respuesta paginada conforme al contrato")
    void shouldReturnPage() throws Exception {
        var query = new AuditQuery("products", 2L, null, 0, 20);
        var event = new AuditEvent(1L, null, "CREATE", "products", 2L,
                Instant.parse("2026-12-06T15:00:00Z"), null, Map.of("name", "Mouse"));
        when(useCase.execute(query)).thenReturn(new AuditPage(List.of(event), 0, 20, 1));
        mvc.perform(get("/api/v1/audit-events").param("entityName", "products").param("entityId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].eventId").value(1))
                .andExpect(jsonPath("$.items[0].occurredAt").value("2026-12-06T15:00:00Z"))
                .andExpect(jsonPath("$.items[0].newData.name").value("Mouse"))
                .andExpect(jsonPath("$.items[0].userId").hasJsonPath())
                .andExpect(jsonPath("$.items[0].oldData").hasJsonPath())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1));
        verify(useCase).execute(query);
    }

    @Test
    @DisplayName("Debe retornar 400 para una paginación inválida")
    void shouldReturnBadRequest() throws Exception {
        when(useCase.execute(new AuditQuery(null, null, null, 0, 101)))
                .thenThrow(new BusinessException("INVALID_REQUEST", "Paginación inválida."));
        mvc.perform(get("/api/v1/audit-events").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
