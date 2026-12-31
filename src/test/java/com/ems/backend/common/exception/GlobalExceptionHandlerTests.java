package com.ems.backend.common.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.ems.backend.common.response.ApiResponse;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

class GlobalExceptionHandlerTests {

    private final GlobalExceptionHandler exceptionHandler = new GlobalExceptionHandler();

    @Test
    void databaseErrorsDoNotExposeInternalDetails() {
        HttpServletRequest request = request("/api/employees");
        String databaseDetails = "duplicate key value violates constraint employees_email_key";

        ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleConflict(
                new DataIntegrityViolationException(databaseDetails),
                request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("The request conflicts with existing data.", response.getBody().message());
        assertEquals("/api/employees", response.getBody().path());
        assertFalse(response.getBody().message().contains(databaseDetails));
    }

    @Test
    void unexpectedErrorsReturnGenericMessage() {
        HttpServletRequest request = request("/api/employees");

        ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleUnexpected(
                new RuntimeException("internal SQL and connection details"),
                request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("Something went wrong. Please try again later.", response.getBody().message());
        assertFalse(response.getBody().message().contains("internal SQL"));
    }

    private HttpServletRequest request(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(path);
        request.setMethod("GET");
        return request;
    }
}
