package ru.lomg.twitter.messages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import ru.lomg.twitter.messages.entity.ReactionEntity;

import java.util.List;

public interface ReactionRepository extends JpaRepository<ReactionEntity, Long> {
    @Modifying
    @Query(value = """
            INSERT INTO reactions(message_id, user_id, type)
            VALUES (:messageId, :userId, :type)
            ON CONFLICT (message_id, user_id) DO UPDATE SET type = EXCLUDED.type
            """, nativeQuery = true)
    void upsert(long messageId, long userId, String type);

    @Query("""
            SELECT r.messageId AS messageId, r.reactionType AS type, COUNT(r) AS amount
            FROM ReactionEntity r WHERE r.messageId IN :messageIds
            GROUP BY r.messageId, r.reactionType
            """)
    List<MessageReactionCount> countForMessages(@Param("messageIds") List<Long> messageIds);

    interface MessageReactionCount extends ReactionCount {
        long getMessageId();
    }

    void deleteByMessageIdAndUserId(long messageId, long userId);

    @Query(
            """
            SELECT r.reactionType AS type, COUNT(r) AS amount
            FROM ReactionEntity r
            WHERE r.messageId = :messageId
            GROUP BY r.reactionType
            """)
    List<ReactionCount> countByType(@Param("messageId") long messageId);

    interface ReactionCount {
        String getType();

        long getAmount();
    }
}
