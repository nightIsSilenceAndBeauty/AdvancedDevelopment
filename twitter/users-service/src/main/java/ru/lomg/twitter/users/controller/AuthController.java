package ru.lomg.twitter.users.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ru.lomg.twitter.users.dto.AuthRequests.Login;
import ru.lomg.twitter.users.dto.AuthRequests.Register;
import ru.lomg.twitter.users.service.AuthService;

import ru.lomg.twitter.users.dto.UserResponses.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Authentication register(@Valid @RequestBody Register request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public Authentication login(@Valid @RequestBody Login request) {
        return authService.login(request);
    }
}
