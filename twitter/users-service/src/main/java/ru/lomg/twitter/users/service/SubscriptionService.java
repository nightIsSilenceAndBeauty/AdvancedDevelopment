package ru.lomg.twitter.users.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import ru.lomg.twitter.users.entity.SubscriptionId;
import ru.lomg.twitter.users.repository.SubscriptionRepository;
import ru.lomg.twitter.users.repository.UserRepository;
import ru.lomg.twitter.users.repository.UserRoleRepository;
import ru.lomg.twitter.users.security.JwtService;

import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@Service
public class SubscriptionService {
    private final SubscriptionRepository subscriptions;
    private final UserRepository users;
    private final UserRoleRepository userRoles;
    private final JwtService jwt;
    private final String serviceToken;

    public SubscriptionService(
            SubscriptionRepository subscriptions,
            UserRepository users,
            UserRoleRepository userRoles,
            JwtService jwt,
            @Value("${app.service-token}") String serviceToken) {
        this.subscriptions = subscriptions;
        this.users = users;
        this.userRoles = userRoles;
        this.jwt = jwt;
        this.serviceToken = serviceToken;
    }

    @org.springframework.transaction.annotation.Transactional
    public void subscribe(String authorization, long producerId) {
        long subscriberId = jwt.userId(authorization);
        if (subscriberId == producerId) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "Нельзя подписаться на себя");
        }
        requireRole(subscriberId, "subscriber");
        if (!users.existsById(producerId) || !userRoles.hasRole(producerId, "producer")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Автор не найден");
        }
        subscriptions.insertIfAbsent(subscriberId, producerId);
    }

    public void unsubscribe(String authorization, long producerId) {
        long subscriberId = jwt.userId(authorization);
        requireRole(subscriberId, "subscriber");
        subscriptions.deleteById(new SubscriptionId(subscriberId, producerId));
    }

    public ProducerIds mySubscriptions(String authorization, Integer page, Integer limit) {
        long subscriberId = jwt.userId(authorization);
        requireRole(subscriberId, "subscriber");
        return new ProducerIds(subscriptions.findProducerIds(subscriberId, pagination(page, limit)));
    }

    public SubscriberIds subscribers(String authorization, long producerId, Integer page, Integer limit) {
        long currentUserId = jwt.userId(authorization);
        requireRole(currentUserId, "producer");
        if (currentUserId != producerId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return new SubscriberIds(subscriptions.findSubscriberIds(producerId, pagination(page, limit)));
    }

    public ProducerIds internalSubscriptions(long userId, String token) {
        requireServiceToken(token);
        return new ProducerIds(subscriptions.findProducerIds(userId, Pageable.unpaged()));
    }

    public record ProducerIds(List<Long> producer_ids) {}

    public record SubscriberIds(List<Long> subscriber_ids) {}

    private Pageable pagination(Integer page, Integer limit) {
        if (page == null && limit == null) {
            return Pageable.unpaged();
        }
        int index = page == null ? 0 : page;
        int size = limit == null ? 20 : limit;
        if (index < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or limit");
        }
        return PageRequest.of(index, size);
    }

    public record AccountAccess(boolean active, java.util.List<String> roles) {}

    public AccountAccess accountAccess(long userId, String token) {
        requireServiceToken(token);
        return new AccountAccess(users.existsById(userId), userRoles.findRoleNamesByUserId(userId));
    }

    private void requireServiceToken(String token) {
        if (!java.security.MessageDigest.isEqual(
                serviceToken.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                token.getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Недействительный сервисный токен");
        }
    }

    private void requireRole(long userId, String role) {
        if (!userRoles.hasRole(userId, role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }
}
