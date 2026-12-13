package ru.lomg.twitter.messages.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import ru.lomg.twitter.messages.client.UsersClient;
import ru.lomg.twitter.messages.security.JwtService;

import ru.lomg.twitter.messages.dto.MessageResponses.Page;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Service
public class FeedService {
    private final JwtService jwt;
    private final UsersClient users;
    private final MessageService messages;

    public FeedService(JwtService jwt, UsersClient users, MessageService messages) {
        this.jwt = jwt;
        this.users = users;
        this.messages = messages;
    }

    public Page feed(String authorization, int limit, String cursor) {
        Map<String, Object> claims = jwt.read(authorization);
        Object rolesValue = claims.get("roles");
        if (!(rolesValue instanceof Collection<?> roles) || !roles.contains("subscriber")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Требуется роль subscriber");
        }
        List<Long> producerIds = users.subscriptions(Long.parseLong((String) claims.get("sub")));
        return messages.pageForAuthors(producerIds, limit, cursor);
    }
}
