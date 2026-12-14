package ru.lomg.twitter.users.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import ru.lomg.twitter.users.security.JwtService;

@RestController
public class GitHubAuthController {
    public static final String LINK_USER = GitHubAuthController.class.getName() + ".linkUser";

    private final JwtService jwt;
    private final boolean enabled;

    public GitHubAuthController(JwtService jwt, @Value("${app.github.enabled:false}") boolean enabled) {
        this.jwt = jwt;
        this.enabled = enabled;
    }

    @PostMapping("/api/v1/auth/github/link")
    public GitHubLink link(@RequestHeader("Authorization") String authorization, HttpServletRequest request) {
        if (!enabled) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "GitHub login is disabled");
        }
        long userId = jwt.userId(authorization);
        var previous = request.getSession(false);
        if (previous != null) {
            previous.invalidate();
        }
        var session = request.getSession(true);
        session.setMaxInactiveInterval(300);
        session.setAttribute(LINK_USER, userId);
        return new GitHubLink("/oauth2/authorization/github");
    }

    public record GitHubLink(String authorization_url) {}
}
