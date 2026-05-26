package com.booknext.auth.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TestControllerTest {

    private final TestController testController = new TestController();

    @Test
    void publicApiReturnsExpectedMessage() {
        assertEquals("Public API", testController.publicApi());
    }

    @Test
    void userApiReturnsExpectedMessage() {
        assertEquals("User API working", testController.userApi());
    }

    @Test
    void adminApiReturnsExpectedMessage() {
        assertEquals("Admin API working", testController.adminApi());
    }
}
