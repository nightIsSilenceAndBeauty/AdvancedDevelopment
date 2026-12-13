package ru.lomg.twitter.users.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ru.lomg.twitter.users.dto.AuthRequests.Login;
import ru.lomg.twitter.users.dto.AuthRequests.Register;
import ru.lomg.twitter.users.entity.RoleEntity;
import ru.lomg.twitter.users.entity.UserEntity;
import ru.lomg.twitter.users.entity.UserRoleEntity;
import ru.lomg.twitter.users.repository.RoleRepository;
import ru.lomg.twitter.users.repository.UserRepository;
import ru.lomg.twitter.users.repository.UserRoleRepository;
import ru.lomg.twitter.users.security.JwtService;

import java.util.List;
import ru.lomg.twitter.users.dto.UserResponses.*;

@Service
public class AuthService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final UserRoleRepository userRoles;
    private final PasswordEncoder passwords;
    private final JwtService jwt;

    public AuthService(
            UserRepository users,
            RoleRepository roles,
            UserRoleRepository userRoles,
            PasswordEncoder passwords,
            JwtService jwt) {
        this.users = users;
        this.roles = roles;
        this.userRoles = userRoles;
        this.passwords = passwords;
        this.jwt = jwt;
    }

    @Transactional
    public Authentication register(Register request) {
        try {
            UserEntity user =
                    users.save(
                            new UserEntity(
                                    request.first_name(),
                                    request.last_name(),
                                    request.email().trim(),
                                    request.phone_number(),
                                    passwords.encode(request.password())));
            RoleEntity baseRole =
                    roles.findByName("user")
                            .orElseThrow(() ->
                                    new IllegalStateException("Базовая роль user не найдена"));
            userRoles.save(new UserRoleEntity(user, baseRole));
            return authResponse(user);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            for (Throwable cause = e; cause != null; cause = cause.getCause()) {
                if (cause instanceof org.hibernate.exception.ConstraintViolationException violation) {
                    String constraint = violation.getConstraintName();
                    if ("uq_users_email".equals(constraint) || "uq_users_phone".equals(constraint)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT, "Email или телефон уже используются", e);
                    }
                }
            }
            throw e;
        }
    }

    public Authentication login(Login request) {
        UserEntity user =
                users.findByEmailIgnoreCase(request.email())
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.UNAUTHORIZED, "Неверный email или пароль"));
        if (!passwords.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Неверный email или пароль");
        }
        return authResponse(user);
    }

    private Authentication authResponse(UserEntity user) {
        List<String> assignedRoles = userRoles.findRoleNamesByUserId(user.getId());
        var profile = new PrivateProfile(user.getId(), user.getFirstName(), user.getLastName(),
                user.getEmail(), user.getPhoneNumber(), user.getCreatedAt(), assignedRoles);
        return new Authentication(profile, jwt.issue(user.getId(), assignedRoles));
    }
}
