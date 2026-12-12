package com.financetrack.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void validationReturns400WithFieldMessage() {
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        BindingResult errors = mock(BindingResult.class);
        when(exception.getBindingResult()).thenReturn(errors);
        when(errors.getFieldErrors()).thenReturn(List.of(
                new FieldError("expense", "amount", "must be positive")));

        var result = handler.validationError(exception);
        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        assertEquals(400, result.getBody().get("status"));
        assertEquals("amount: must be positive", result.getBody().get("message"));
        assertTrue(((String) result.getBody().get("timestamp")).contains("T"));
    }

    @Test
    void validationWithoutFieldErrorsUsesFallback() {
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        BindingResult errors = mock(BindingResult.class);
        when(exception.getBindingResult()).thenReturn(errors);
        when(errors.getFieldErrors()).thenReturn(List.of());

        var result = handler.validationError(exception);
        assertEquals(400, result.getStatusCode().value());
        assertEquals("Invalid input", result.getBody().get("message"));
    }

    @Test
    void duplicateDataReturns409WithoutLeakingDatabaseDetails() {
        var result = handler.databaseError(new DataIntegrityViolationException(
                "duplicate key: private database detail"));
        assertEquals(HttpStatus.CONFLICT, result.getStatusCode());
        assertEquals(409, result.getBody().get("status"));
        assertEquals("Record conflicts with existing data", result.getBody().get("message"));
        assertFalse(result.getBody().toString().contains("private database detail"));
    }

    @Test
    void explicitStatusReasonIsPreserved() {
        var result = handler.requestError(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Loan not found"));
        assertEquals(404, result.getStatusCode().value());
        assertEquals("Loan not found", result.getBody().get("message"));
    }

    @Test
    void missingStatusReasonUsesSafeFallback() {
        var result = handler.requestError(
                new ResponseStatusException(HttpStatus.FORBIDDEN));
        assertEquals(403, result.getStatusCode().value());
        assertEquals("Request rejected", result.getBody().get("message"));
    }
}
