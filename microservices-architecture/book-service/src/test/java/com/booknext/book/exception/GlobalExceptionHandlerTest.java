package com.booknext.book.exception;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleRuntime() {
        Map<String, String> res = handler.handleRuntime(new RuntimeException("oops"));
        assertEquals("oops", res.get("error"));
    }
}
