package com.booknext.wishlist.exception;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.lang.reflect.Method;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void notFound() {
        ResponseEntity<Map<String, String>> res =
                handler.handleNotFound(new ResourceNotFoundException("missing"));
        assertEquals(404, res.getStatusCode().value());
        assertEquals("missing", res.getBody().get("error"));
    }

    @Test
    void runtime() {
        ResponseEntity<Map<String, String>> res =
                handler.handleRuntime(new RuntimeException("bad"));
        assertEquals(400, res.getStatusCode().value());
        assertEquals("bad", res.getBody().get("error"));
    }

    @Test
    void validation() throws Exception {
        Object target = new Object();
        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(target, "target");
        binding.addError(new FieldError("target", "bookId", "required"));
        Method dummy = GlobalExceptionHandlerTest.class.getDeclaredMethod("dummy", String.class);
        MethodParameter mp = new MethodParameter(dummy, 0);
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(mp, binding);
        ResponseEntity<Map<String, String>> res = handler.handleValidation(ex);
        assertEquals(400, res.getStatusCode().value());
        assertEquals("required", res.getBody().get("bookId"));
    }

    @SuppressWarnings("unused")
    private void dummy(String ignored) {
    }

    @Test
    void general() {
        ResponseEntity<Map<String, String>> res =
                handler.handleGeneral(new Exception("x"));
        assertEquals(500, res.getStatusCode().value());
        assertTrue(res.getBody().get("error").contains("unexpected"));
    }
}
