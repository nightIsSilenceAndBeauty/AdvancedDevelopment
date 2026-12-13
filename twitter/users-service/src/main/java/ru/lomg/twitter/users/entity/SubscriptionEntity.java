package ru.lomg.twitter.users.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "subscriptions")
public class SubscriptionEntity {
    @EmbeddedId private SubscriptionId id;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected SubscriptionEntity() {}

    public SubscriptionEntity(long subscriberId, long producerId) {
        this.id = new SubscriptionId(subscriberId, producerId);
    }

    @PrePersist
    void beforeInsert() {
        if (createdAt == null) createdAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public SubscriptionId getId() {
        return id;
    }
}
