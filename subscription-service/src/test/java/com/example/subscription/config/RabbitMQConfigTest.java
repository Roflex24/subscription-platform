package com.example.subscription.config;

import com.example.subscription.dto.SubscriptionEvent;
import com.example.subscription.enums.SubscriptionType;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.support.converter.MessageConverter;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RabbitMQConfigTest {

    private final RabbitMQConfig config = new RabbitMQConfig();

    @Test
    void messageConverter_shouldRoundTripLocalDateFieldsWithoutThrowing() {
        MessageConverter converter = config.messageConverter();

        SubscriptionEvent event = SubscriptionEvent.builder()
                .eventType(SubscriptionEvent.EventType.ACTIVATED)
                .subscriptionId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .subscriptionType(SubscriptionType.PRO)
                .subscriptionName("PRO")
                .activationDate(LocalDate.of(2026, 7, 15))
                .active(true)
                .build();

        Message message = converter.toMessage(event, new org.springframework.amqp.core.MessageProperties());
        Object roundTripped = converter.fromMessage(message);

        assertThat(roundTripped).isInstanceOf(SubscriptionEvent.class);
        SubscriptionEvent result = (SubscriptionEvent) roundTripped;
        assertThat(result.getActivationDate()).isEqualTo(LocalDate.of(2026, 7, 15));
        assertThat(result.getSubscriptionType()).isEqualTo(SubscriptionType.PRO);
        assertThat(result.isActive()).isTrue();
    }
}
