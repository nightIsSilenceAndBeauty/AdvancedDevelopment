package ru.lomg.twitter.messages.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ru.lomg.twitter.messages.dto.MessageRequests.Message;
import ru.lomg.twitter.messages.dto.MessageResponses.Page;
import ru.lomg.twitter.messages.dto.MessageResponses.Post;
import ru.lomg.twitter.messages.dto.MessageResponses.ReactionSummary;
import ru.lomg.twitter.messages.entity.MessageEntity;
import ru.lomg.twitter.messages.repository.MessageRepository;
import ru.lomg.twitter.messages.repository.ReactionRepository;
import ru.lomg.twitter.messages.security.JwtService;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MessageService {
    private final MessageRepository messages;
    private final ReactionRepository reactions;
    private final JwtService jwt;

    public MessageService(
            MessageRepository messages, ReactionRepository reactions, JwtService jwt) {
        this.messages = messages;
        this.reactions = reactions;
        this.jwt = jwt;
    }

    @Transactional
    public Post create(String authorization, Message request) {
        Map<String, Object> claims = jwt.read(authorization);
        requireRole(claims, "producer");
        MessageEntity message =
                messages.save(new MessageEntity(userId(claims), request.text().trim()));
        return addReactionCounts(message);
    }

    public Post get(long messageId) {
        return addReactionCounts(findMessage(messageId));
    }

    public Page list(Long authorId, int limit, String cursor) {
        return pageMessages(authorId == null ? null : List.of(authorId), limit, cursor);
    }

    public Page pageForAuthors(List<Long> authorIds, int limit, String cursor) {
        return pageMessages(authorIds, limit, cursor);
    }

    @Transactional
    public Post update(String authorization, long messageId, Message request) {
        long userId = jwt.userId(authorization);
        MessageEntity message = findMessage(messageId);
        if (!message.getAuthorId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Изменять сообщение может только автор");
        }
        message.setText(request.text().trim());
        return addReactionCounts(messages.save(message));
    }

    @Transactional
    public void delete(String authorization, long messageId) {
        Map<String, Object> claims = jwt.read(authorization);
        long userId = userId(claims);
        MessageEntity message = findMessage(messageId);
        if (!message.getAuthorId().equals(userId) && !hasRole(claims, "administrator")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Удалить сообщение может только автор или администратор");
        }
        messages.delete(message);
    }

    public MessageEntity findMessage(long messageId) {
        return messages.findById(messageId)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Сообщение не найдено"));
    }

    private Page pageMessages(List<Long> authorIds, int limit, String cursor) {
        if (limit < 1 || limit > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "limit должен быть от 1 до 100");
        }
        if (authorIds != null && authorIds.isEmpty()) {
            return new Page(List.of(), null, false);
        }

        Cursor point = decodeCursor(cursor);
        PageRequest request = PageRequest.of(0, limit + 1);
        List<MessageEntity> rows;
        if (authorIds == null) {
            rows =
                    point == null
                            ? messages.findAllByOrderByCreatedAtDescIdDesc(request)
                            : messages.findAllAfter(point.createdAt(), point.id(), request);
        } else if (authorIds.size() == 1) {
            long authorId = authorIds.get(0);
            rows =
                    point == null
                            ? messages.findByAuthorIdOrderByCreatedAtDescIdDesc(authorId, request)
                            : messages.findByAuthorAfter(
                                    authorId, point.createdAt(), point.id(), request);
        } else {
            rows =
                    point == null
                            ? messages.findByAuthorIdInOrderByCreatedAtDescIdDesc(
                                    authorIds, request)
                            : messages.findFeedAfter(
                                    authorIds, point.createdAt(), point.id(), request);
        }

        boolean hasMore = rows.size() > limit;
        rows = rows.subList(0, Math.min(rows.size(), limit));
        Map<Long, Map<String, Long>> counts = new java.util.HashMap<>();
        if (!rows.isEmpty()) {
            for (var count : reactions.countForMessages(rows.stream().map(MessageEntity::getId).toList())) {
                counts.computeIfAbsent(count.getMessageId(), id -> new LinkedHashMap<>())
                        .put(count.getType(), count.getAmount());
            }
        }
        List<Post> items = rows.stream()
                .map(message -> withReactionCounts(message, counts.getOrDefault(message.getId(), Map.of())))
                .toList();
        String nextCursor = hasMore ? encodeCursor(rows.get(rows.size() - 1)) : null;
        return new Page(items, nextCursor, hasMore);
    }

    private Post addReactionCounts(MessageEntity message) {
        List<ReactionRepository.ReactionCount> counts = reactions.countByType(message.getId());
        Map<String, Long> byType = new LinkedHashMap<>();
        for (var count : counts) {
            byType.put(count.getType(), count.getAmount());
        }
        return withReactionCounts(message, byType);
    }

    private Post withReactionCounts(MessageEntity message, Map<String, Long> byType) {
        return new Post(message.getId(), message.getAuthorId(), message.getText(),
                message.getCreatedAt(), message.getUpdatedAt(), ReactionSummary.from(byType));
    }

    private Cursor decodeCursor(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }
        try {
            String decoded =
                    new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = decoded.split("\\|", 2);
            return new Cursor(OffsetDateTime.parse(parts[0]), Long.parseLong(parts[1]));
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Некорректный cursor");
        }
    }

    private String encodeCursor(MessageEntity message) {
        String value = message.getCreatedAt() + "|" + message.getId();
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private long userId(Map<String, Object> claims) {
        return Long.parseLong((String) claims.get("sub"));
    }

    private boolean hasRole(Map<String, Object> claims, String role) {
        Object value = claims.get("roles");
        return value instanceof Collection<?> roles && roles.contains(role);
    }

    private void requireRole(Map<String, Object> claims, String role) {
        if (!hasRole(claims, role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Требуется роль " + role);
        }
    }

    private record Cursor(OffsetDateTime createdAt, long id) {}
}
