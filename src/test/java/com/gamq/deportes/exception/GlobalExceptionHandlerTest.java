package com.gamq.deportes.exception;

import com.gamq.deportes.dto.response.ApiError;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {
    @Test
    void returnsBusinessValidationReasonAsBadRequest() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/reservas-services/book");

        ResponseEntity<ApiError> response = handler.handleInvalidRequest(
                new IllegalArgumentException("La sesión requiere fecha"), request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("INVALID_REQUEST", response.getBody().getCode());
        assertEquals("La sesión requiere fecha", response.getBody().getMessage());
    }
}
