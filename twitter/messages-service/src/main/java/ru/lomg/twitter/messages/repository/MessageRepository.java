package ru.lomg.twitter.messages.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ru.lomg.twitter.messages.entity.MessageEntity;

import java.time.OffsetDateTime;
import java.util.List;

public interface MessageRepository extends JpaRepository<MessageEntity, Long> {
    List<MessageEntity> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

    List<MessageEntity> findByAuthorIdOrderByCreatedAtDescIdDesc(long authorId, Pageable pageable);

    @Query(
            """
            SELECT m FROM MessageEntity m
            WHERE m.createdAt < :createdAt
               OR (m.createdAt = :createdAt AND m.id < :id)
            ORDER BY m.createdAt DESC, m.id DESC
            """)
    List<MessageEntity> findAllAfter(
            @Param("createdAt") OffsetDateTime createdAt, @Param("id") long id, Pageable pageable);

    @Query(
            """
            SELECT m FROM MessageEntity m
            WHERE m.authorId = :authorId
              AND (m.createdAt < :createdAt
                OR (m.createdAt = :createdAt AND m.id < :id))
            ORDER BY m.createdAt DESC, m.id DESC
            """)
    List<MessageEntity> findByAuthorAfter(
            @Param("authorId") long authorId,
            @Param("createdAt") OffsetDateTime createdAt,
            @Param("id") long id,
            Pageable pageable);

    List<MessageEntity> findByAuthorIdInOrderByCreatedAtDescIdDesc(
            List<Long> authorIds, Pageable pageable);

    @Query(
            """
            SELECT m FROM MessageEntity m
            WHERE m.authorId IN :authorIds
              AND (m.createdAt < :createdAt
                OR (m.createdAt = :createdAt AND m.id < :id))
            ORDER BY m.createdAt DESC, m.id DESC
            """)
    List<MessageEntity> findFeedAfter(
            @Param("authorIds") List<Long> authorIds,
            @Param("createdAt") OffsetDateTime createdAt,
            @Param("id") long id,
            Pageable pageable);
}
