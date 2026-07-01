package com.example.cache.config;

import com.example.cache.dto.InvoiceEvent;
import com.example.cache.dto.SubscriptionType;
import com.example.cache.listener.InvoiceEventListener;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.SmartMessageConverter;
import org.springframework.core.MethodParameter;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RabbitMQConfigTest {

    private final RabbitMQConfig config = new RabbitMQConfig();

    @Test
    void messageConverter_shouldResolveListenerParameterTypeAndRoundTripLocalDateFields() throws Exception {
        SmartMessageConverter converter = (SmartMessageConverter) config.messageConverter();

        InvoiceEvent event = new InvoiceEvent();
        event.setInvoiceId(UUID.randomUUID());
        event.setUserId(UUID.randomUUID());
        event.setBillingDate(LocalDate.of(2026, 8, 1));
        event.setAmount(new BigDecimal("200.00"));
        event.setSubscriptionType(SubscriptionType.PRO);
        event.setSubscriptionName("PRO");
        event.setActivationDate(LocalDate.of(2026, 7, 1));

        Message message = converter.toMessage(event, new MessageProperties());

        Method listenerMethod = InvoiceEventListener.class.getMethod("handle", InvoiceEvent.class);
        MethodParameter conversionHint = new MethodParameter(listenerMethod, 0);

        Object roundTripped = converter.fromMessage(message, conversionHint);

        assertThat(roundTripped).isInstanceOf(InvoiceEvent.class);
        InvoiceEvent result = (InvoiceEvent) roundTripped;
        assertThat(result.getBillingDate()).isEqualTo(LocalDate.of(2026, 8, 1));
        assertThat(result.getActivationDate()).isEqualTo(LocalDate.of(2026, 7, 1));
        assertThat(result.getAmount()).isEqualTo(new BigDecimal("200.00"));
    }

    @Test
    void messageConverter_shouldResolveSubscriptionEventListenerParameterType() throws Exception {
        SmartMessageConverter converter = (SmartMessageConverter) config.messageConverter();

        com.example.cache.dto.SubscriptionEvent event = new com.example.cache.dto.SubscriptionEvent();
        event.setEventType(com.example.cache.dto.SubscriptionEvent.EventType.ACTIVATED);
        event.setSubscriptionId(UUID.randomUUID());
        event.setUserId(UUID.randomUUID());
        event.setSubscriptionType(SubscriptionType.BASIC);
        event.setSubscriptionName("Basic");
        event.setActivationDate(LocalDate.of(2026, 9, 1));
        event.setActive(true);

        Message message = converter.toMessage(event, new MessageProperties());

        Method listenerMethod = com.example.cache.listener.SubscriptionEventListener.class
                .getMethod("handle", com.example.cache.dto.SubscriptionEvent.class);
        MethodParameter conversionHint = new MethodParameter(listenerMethod, 0);

        Object roundTripped = converter.fromMessage(message, conversionHint);

        assertThat(roundTripped).isInstanceOf(com.example.cache.dto.SubscriptionEvent.class);
        com.example.cache.dto.SubscriptionEvent result = (com.example.cache.dto.SubscriptionEvent) roundTripped;
        assertThat(result.getActivationDate()).isEqualTo(LocalDate.of(2026, 9, 1));
        assertThat(result.isActive()).isTrue();
    }
}
