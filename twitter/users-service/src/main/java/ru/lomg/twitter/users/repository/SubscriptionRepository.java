package ru.lomg.twitter.users.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import ru.lomg.twitter.users.entity.SubscriptionEntity;
import ru.lomg.twitter.users.entity.SubscriptionId;

import java.util.List;

public interface SubscriptionRepository extends JpaRepository<SubscriptionEntity, SubscriptionId> {
    @Modifying
    @Query(value = """
            INSERT INTO subscriptions(subscriber_id, producer_id)
            VALUES (:subscriberId, :producerId)
            ON CONFLICT (subscriber_id, producer_id) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(long subscriberId, long producerId);

    @Query("""
            SELECT s.id.producerId FROM SubscriptionEntity s
            WHERE s.id.subscriberId = :subscriberId ORDER BY s.id.producerId
            """)
    List<Long> findProducerIds(long subscriberId, org.springframework.data.domain.Pageable pageable);

    @Query("""
            SELECT s.id.subscriberId FROM SubscriptionEntity s
            WHERE s.id.producerId = :producerId ORDER BY s.id.subscriberId
            """)
    List<Long> findSubscriberIds(long producerId, org.springframework.data.domain.Pageable pageable);
}
