package com.example.cache.listener;

import com.example.cache.config.RabbitMQConfig;
import com.example.cache.dto.CachedSubscription;
import com.example.cache.dto.SubscriptionEvent;
import com.example.cache.repository.UserCacheRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionEventListener {

    private final UserCacheRepository cacheRepository;

    @RabbitListener(queues = RabbitMQConfig.SUBSCRIPTION_EVENTS_QUEUE)
    public void handle(SubscriptionEvent event) {
        log.info("Received subscription event: {} for user {}", event.getEventType(), event.getUserId());

        switch (event.getEventType()) {
            case ACTIVATED -> {
                CachedSubscription cached = CachedSubscription.builder()
                        .subscriptionId(event.getSubscriptionId())
                        .type(event.getSubscriptionType())
                        .typeName(event.getSubscriptionName())
                        .activationDate(event.getActivationDate())
                        .deactivationDate(null)
                        .active(true)
                        .build();
                cacheRepository.upsertSubscription(event.getUserId(), cached);
            }
            case DEACTIVATED -> cacheRepository.removeSubscription(event.getUserId(), event.getSubscriptionId());
        }
    }
}
