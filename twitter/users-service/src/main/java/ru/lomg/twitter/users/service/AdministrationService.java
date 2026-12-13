package ru.lomg.twitter.users.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ru.lomg.twitter.users.entity.RoleEntity;
import ru.lomg.twitter.users.entity.UserEntity;
import ru.lomg.twitter.users.entity.UserRoleId;
import ru.lomg.twitter.users.repository.RoleRepository;
import ru.lomg.twitter.users.repository.UserRepository;
import ru.lomg.twitter.users.repository.UserRoleRepository;
import ru.lomg.twitter.users.security.JwtService;

import java.util.List;
import ru.lomg.twitter.users.dto.UserResponses.*;

@Service
public class AdministrationService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final UserRoleRepository userRoles;
    private final JwtService jwt;

    public AdministrationService(
            UserRepository users,
            RoleRepository roles,
            UserRoleRepository userRoles,
            JwtService jwt) {
        this.users = users;
        this.roles = roles;
        this.userRoles = userRoles;
        this.jwt = jwt;
    }

    public List<Role> roles(String authorization) {
        requireAdministrator(authorization);
        return roles.findAll().stream()
                .map(role -> new Role(role.getId(), role.getName()))
                .toList();
    }

    @Transactional
    public PrivateProfile addRole(String authorization, long userId, String roleName) {
        requireAdministrator(authorization);
        UserEntity user =
                users.findById(userId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        RoleEntity role =
                roles.findByName(roleName)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.UNPROCESSABLE_ENTITY, "Неизвестная роль"));
        userRoles.insertIfAbsent(userId, role.getId());
        return privateProfile(user);
    }

    @Transactional
    public PrivateProfile removeRole(String authorization, long userId, String roleName) {
        requireAdministrator(authorization);
        UserEntity user =
                users.findById(userId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!"user".equals(roleName)) {
            roles.findByName(roleName)
                    .ifPresent(role -> userRoles.deleteById(new UserRoleId(userId, role.getId())));
        }
        return privateProfile(user);
    }

    public void deleteUser(String authorization, long userId) {
        requireAdministrator(authorization);
        users.deleteById(userId);
    }

    private void requireAdministrator(String authorization) {
        if (!userRoles.hasRole(jwt.userId(authorization), "administrator")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private PrivateProfile privateProfile(UserEntity user) {
        return new PrivateProfile(user.getId(), user.getFirstName(), user.getLastName(),
                user.getEmail(), user.getPhoneNumber(), user.getCreatedAt(),
                userRoles.findRoleNamesByUserId(user.getId()));
    }
}
