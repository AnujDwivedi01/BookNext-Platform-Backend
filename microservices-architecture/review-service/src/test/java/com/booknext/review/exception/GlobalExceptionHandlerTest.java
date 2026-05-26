package com.booknext.review.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void notFound() {
        ResponseEntity<Map<String, String>> res =
                handler.handleNotFound(new ResourceNotFoundException("x"));
        assertEquals(404, res.getStatusCode().value());
    }

    @Test
    void runtime() {
        ResponseEntity<Map<String, String>> res =
                handler.handleRuntime(new RuntimeException("r"));
        assertEquals(400, res.getStatusCode().value());
        assertEquals("r", res.getBody().get("error"));
    }

    @Test
    void general() {
        ResponseEntity<Map<String, String>> res =
                handler.handleGeneral(new Exception("e"));
        assertEquals(500, res.getStatusCode().value());
        assertTrue(res.getBody().get("error").contains("unexpected"));
    }
}
