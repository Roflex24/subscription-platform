package com.example.cache.listener;

import com.example.cache.dto.CachedSubscription;
import com.example.cache.dto.SubscriptionEvent;
import com.example.cache.dto.SubscriptionType;
import com.example.cache.repository.UserCacheRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SubscriptionEventListenerTest {

    @Mock
    private UserCacheRepository cacheRepository;

    @InjectMocks
    private SubscriptionEventListener listener;

    @Test
    void handle_activatedEvent_shouldUpsertSubscriptionInCache() {
        UUID userId = UUID.randomUUID();
        UUID subscriptionId = UUID.randomUUID();

        SubscriptionEvent event = new SubscriptionEvent();
        event.setEventType(SubscriptionEvent.EventType.ACTIVATED);
        event.setUserId(userId);
        event.setSubscriptionId(subscriptionId);
        event.setSubscriptionType(SubscriptionType.BASIC);
        event.setSubscriptionName("Basic");
        event.setActivationDate(LocalDate.now());
        event.setActive(true);

        listener.handle(event);

        ArgumentCaptor<CachedSubscription> captor = ArgumentCaptor.forClass(CachedSubscription.class);
        verify(cacheRepository).upsertSubscription(eq(userId), captor.capture());

        CachedSubscription cached = captor.getValue();
        assertThat(cached.getSubscriptionId()).isEqualTo(subscriptionId);
        assertThat(cached.isActive()).isTrue();
        assertThat(cached.getType()).isEqualTo(SubscriptionType.BASIC);
    }

    @Test
    void handle_deactivatedEvent_shouldRemoveSubscriptionFromCache() {
        UUID userId = UUID.randomUUID();
        UUID subscriptionId = UUID.randomUUID();

        SubscriptionEvent event = new SubscriptionEvent();
        event.setEventType(SubscriptionEvent.EventType.DEACTIVATED);
        event.setUserId(userId);
        event.setSubscriptionId(subscriptionId);
        event.setActive(false);

        listener.handle(event);

        verify(cacheRepository).removeSubscription(userId, subscriptionId);
    }
}
