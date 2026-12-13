package ru.lomg.twitter.messages.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ru.lomg.twitter.messages.dto.MessageRequests.Reaction;
import ru.lomg.twitter.messages.dto.MessageResponses.ReactionCounts;
import ru.lomg.twitter.messages.dto.MessageResponses.ReactionSummary;
import ru.lomg.twitter.messages.dto.MessageResponses.ReactionUpdate;
import ru.lomg.twitter.messages.repository.MessageRepository;
import ru.lomg.twitter.messages.repository.ReactionRepository;
import ru.lomg.twitter.messages.security.JwtService;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Service
public class ReactionService {
    private static final Set<String> ALLOWED_TYPES =
            Set.of("like", "dislike", "heart", "laugh", "wow", "sad");

    private final ReactionRepository reactions;
    private final MessageRepository messages;
    private final JwtService jwt;

    public ReactionService(
            ReactionRepository reactions, MessageRepository messages, JwtService jwt) {
        this.reactions = reactions;
        this.messages = messages;
        this.jwt = jwt;
    }

    @Transactional
    public ReactionUpdate add(String authorization, long messageId, Reaction request) {
        long userId = jwt.userId(authorization);
        String type = request.type().toLowerCase(java.util.Locale.ROOT);
        if (!ALLOWED_TYPES.contains(type)) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "Недопустимый тип реакции");
        }
        if (!messages.existsById(messageId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Сообщение не найдено");
        }

        reactions.upsert(messageId, userId, type);
        return new ReactionUpdate(messageId, userId, type, countsByType(messageId));
    }

    @Transactional
    public void remove(String authorization, long messageId) {
        reactions.deleteByMessageIdAndUserId(messageId, jwt.userId(authorization));
    }

    public ReactionCounts counts(long messageId) {
        if (!messages.existsById(messageId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Сообщение не найдено");
        }
        ReactionSummary summary = ReactionSummary.from(countsByType(messageId));
        return new ReactionCounts(messageId, summary.total(), summary.by_type());
    }

    private Map<String, Long> countsByType(long messageId) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (ReactionRepository.ReactionCount row : reactions.countByType(messageId)) {
            counts.put(row.getType(), row.getAmount());
        }
        return counts;
    }
}
