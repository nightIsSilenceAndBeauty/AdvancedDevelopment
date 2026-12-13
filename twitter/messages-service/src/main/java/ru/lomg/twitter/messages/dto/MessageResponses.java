package ru.lomg.twitter.messages.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public final class MessageResponses {
    private MessageResponses() {}

    public record ReactionSummary(long total, Map<String, Long> by_type) {
        public static ReactionSummary from(Map<String, Long> counts) {
            return new ReactionSummary(counts.values().stream().mapToLong(Long::longValue).sum(), counts);
        }
    }

    public record Post(
            long id, long author_id, String text, OffsetDateTime created_at,
            OffsetDateTime updated_at, ReactionSummary reactions) {}

    public record Page(List<Post> items, String next_cursor, boolean has_more) {}

    public record ReactionUpdate(long message_id, long user_id, String type, Map<String, Long> counts) {}

    public record ReactionCounts(long message_id, long total, Map<String, Long> by_type) {}
}