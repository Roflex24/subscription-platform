package com.example.subscription.repository;

import com.example.subscription.entity.Subscription;
import com.example.subscription.enums.SubscriptionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    boolean existsByUserIdAndActiveTrue(UUID userId);

    Optional<Subscription> findByUserIdAndTypeAndActiveTrue(UUID userId, SubscriptionType type);

    List<Subscription> findAllByActiveTrue();
}
