package ru.lomg.twitter.users.controller;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ru.lomg.twitter.users.dto.UserRequests.ProfileUpdate;
import ru.lomg.twitter.users.service.UserService;

import java.util.List;
import ru.lomg.twitter.users.dto.UserResponses.*;

@RestController
@RequestMapping("/api/v1")
public class UsersController {
    private final UserService userService;

    public UsersController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/users/me")
    public PrivateProfile me(@RequestHeader("Authorization") String authorization) {
        return userService.me(authorization);
    }

    @PatchMapping("/users/me")
    public PrivateProfile update(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody ProfileUpdate request) {
        return userService.update(authorization, request);
    }

    @GetMapping("/users/{id}")
    public PublicProfile user(@PathVariable long id) {
        return userService.publicProfile(id);
    }

    @GetMapping("/users")
    public List<UserSummary> users(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit) {
        return userService.findUsers(authorization, role, page, limit);
    }
}
