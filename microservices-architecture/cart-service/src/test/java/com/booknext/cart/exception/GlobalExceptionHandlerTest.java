package com.booknext.cart.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void notFound() {
        ResponseEntity<Map<String, String>> res =
                handler.handleNotFound(new ResourceNotFoundException("nope"));
        assertEquals(404, res.getStatusCode().value());
        assertEquals("nope", res.getBody().get("error"));
    }

    @Test
    void runtime() {
        ResponseEntity<Map<String, String>> res =
                handler.handleRuntime(new RuntimeException("bad"));
        assertEquals(400, res.getStatusCode().value());
        assertEquals("bad", res.getBody().get("error"));
    }
}
