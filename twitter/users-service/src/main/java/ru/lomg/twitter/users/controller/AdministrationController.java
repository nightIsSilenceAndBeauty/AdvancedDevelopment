package ru.lomg.twitter.users.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ru.lomg.twitter.users.dto.UserRequests.RoleChange;
import ru.lomg.twitter.users.service.AdministrationService;

import java.util.List;
import ru.lomg.twitter.users.dto.UserResponses.*;

@RestController
@RequestMapping("/api/v1")
public class AdministrationController {
    private final AdministrationService administrationService;

    public AdministrationController(AdministrationService administrationService) {
        this.administrationService = administrationService;
    }

    @GetMapping("/roles")
    public List<Role> roles(@RequestHeader("Authorization") String authorization) {
        return administrationService.roles(authorization);
    }

    @PostMapping("/users/{id}/roles")
    public PrivateProfile addRole(
            @RequestHeader("Authorization") String authorization,
            @PathVariable long id,
            @Valid @RequestBody RoleChange request) {
        return administrationService.addRole(authorization, id, request.role());
    }

    @DeleteMapping("/users/{id}/roles/{role}")
    public PrivateProfile removeRole(
            @RequestHeader("Authorization") String authorization,
            @PathVariable long id,
            @PathVariable String role) {
        return administrationService.removeRole(authorization, id, role);
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(
            @RequestHeader("Authorization") String authorization, @PathVariable long id) {
        administrationService.deleteUser(authorization, id);
    }
}
