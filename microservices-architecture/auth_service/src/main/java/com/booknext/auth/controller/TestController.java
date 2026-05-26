package com.booknext.auth.controller;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/")
public class TestController {

    @GetMapping("public")
    public String publicApi() {
        return "Public API";
    }

    @GetMapping("user/test")
    public String userApi() {
        return "User API working";
    }

    @GetMapping("admin/test")
    public String adminApi() {
        return "Admin API working";
    }
}