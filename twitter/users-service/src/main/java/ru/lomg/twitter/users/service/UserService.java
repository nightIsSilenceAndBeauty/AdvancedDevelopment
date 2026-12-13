package ru.lomg.twitter.users.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ru.lomg.twitter.users.dto.UserRequests.ProfileUpdate;
import ru.lomg.twitter.users.entity.UserEntity;
import ru.lomg.twitter.users.repository.UserRepository;
import ru.lomg.twitter.users.repository.UserRoleRepository;
import ru.lomg.twitter.users.security.JwtService;

import java.util.List;
import ru.lomg.twitter.users.dto.UserResponses.*;

@Service
public class UserService {
    private final UserRepository users;
    private final UserRoleRepository userRoles;
    private final JwtService jwt;

    public UserService(UserRepository users, UserRoleRepository userRoles, JwtService jwt) {
        this.users = users;
        this.userRoles = userRoles;
        this.jwt = jwt;
    }

    public PrivateProfile me(String authorization) {
        return privateProfile(jwt.userId(authorization));
    }

    @Transactional
    public PrivateProfile update(String authorization, ProfileUpdate request) {
        long userId = jwt.userId(authorization);
        UserEntity user = findUser(userId);
        if (request.first_name() != null) user.setFirstName(request.first_name());
        if (request.last_name() != null) user.setLastName(request.last_name());
        if (request.phone_number() != null) user.setPhoneNumber(request.phone_number());
        users.save(user);
        return privateProfile(userId);
    }

    public PublicProfile publicProfile(long userId) {
        UserEntity user = findUser(userId);
        return new PublicProfile(user.getId(), user.getFirstName(), user.getLastName(),
                user.getCreatedAt(), userRoles.findRoleNamesByUserId(userId));
    }

    public List<UserSummary> findUsers(String authorization, String role, Integer page, Integer limit) {
        requireRole(jwt.userId(authorization), "user");
        int requestedPage = page == null ? 0 : page;
        int requestedLimit = limit == null ? 20 : limit;
        if (requestedPage < 0 || requestedLimit < 1 || requestedLimit > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or limit");
        }
        var pageable = page == null && limit == null
                ? org.springframework.data.domain.Pageable.unpaged()
                : org.springframework.data.domain.PageRequest.of(requestedPage, requestedLimit);
        List<UserEntity> found = role == null
                ? users.findAllByOrderByIdAsc(pageable)
                : userRoles.findUsersByRoleName(role, pageable);
        return found.stream()
                .map(user -> new UserSummary(user.getId(), user.getFirstName(), user.getLastName()))
                .toList();
    }

    public PrivateProfile privateProfile(long userId) {
        UserEntity user = findUser(userId);
        return new PrivateProfile(user.getId(), user.getFirstName(), user.getLastName(),
                user.getEmail(), user.getPhoneNumber(), user.getCreatedAt(),
                userRoles.findRoleNamesByUserId(user.getId()));
    }

    public void requireRole(long userId, String role) {
        if (!userRoles.hasRole(userId, role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private UserEntity findUser(long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
