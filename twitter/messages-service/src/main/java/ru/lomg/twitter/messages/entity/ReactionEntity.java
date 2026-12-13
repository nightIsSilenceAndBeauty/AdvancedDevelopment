package ru.lomg.twitter.messages.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "reactions")
public class ReactionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "message_id", nullable = false)
    private Long messageId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "type", nullable = false, length = 20)
    private String reactionType;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected ReactionEntity() {}

    public ReactionEntity(long messageId, long userId, String type) {
        this.messageId = messageId;
        this.userId = userId;
        this.reactionType = type;
    }

    @PrePersist
    void beforeInsert() {
        createdAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() {
        return id;
    }

    public Long getMessageId() {
        return messageId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getType() {
        return reactionType;
    }

    public void setType(String type) {
        this.reactionType = type;
    }
}
