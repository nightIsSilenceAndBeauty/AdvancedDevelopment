package ru.lomg.twitter.users.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class SubscriptionId implements Serializable {
    @Column(name = "subscriber_id")
    private Long subscriberId;

    @Column(name = "producer_id")
    private Long producerId;

    protected SubscriptionId() {}

    public SubscriptionId(Long subscriberId, Long producerId) {
        this.subscriberId = subscriberId;
        this.producerId = producerId;
    }

    public Long getSubscriberId() {
        return subscriberId;
    }

    public Long getProducerId() {
        return producerId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof SubscriptionId that)) return false;
        return Objects.equals(subscriberId, that.subscriberId)
                && Objects.equals(producerId, that.producerId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(subscriberId, producerId);
    }
}
