package com.example.subscription.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String SUBSCRIPTION_EXCHANGE = "subscription.exchange";
    public static final String INVOICE_EXCHANGE = "invoice.exchange";

    public static final String SUBSCRIPTION_EVENTS_QUEUE = "subscription.events.queue";
    public static final String INVOICE_EVENTS_QUEUE = "invoice.events.queue";

    public static final String SUBSCRIPTION_ROUTING_KEY = "subscription.events";
    public static final String INVOICE_ROUTING_KEY = "invoice.events";

    public static final String DLX_EXCHANGE = "dlx.exchange";
    public static final String DLX_SUBSCRIPTION_QUEUE = "dlx.subscription.queue";
    public static final String DLX_INVOICE_QUEUE = "dlx.invoice.queue";

    @Bean
    public MessageConverter messageConverter() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(mapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }

    @Bean
    public DirectExchange dlxExchange() {
        return new DirectExchange(DLX_EXCHANGE, true, false);
    }

    @Bean
    public Queue dlxSubscriptionQueue() {
        return QueueBuilder.durable(DLX_SUBSCRIPTION_QUEUE).build();
    }

    @Bean
    public Queue dlxInvoiceQueue() {
        return QueueBuilder.durable(DLX_INVOICE_QUEUE).build();
    }

    @Bean
    public Binding dlxSubscriptionBinding() {
        return BindingBuilder.bind(dlxSubscriptionQueue()).to(dlxExchange()).with(SUBSCRIPTION_ROUTING_KEY);
    }

    @Bean
    public Binding dlxInvoiceBinding() {
        return BindingBuilder.bind(dlxInvoiceQueue()).to(dlxExchange()).with(INVOICE_ROUTING_KEY);
    }

    @Bean
    public DirectExchange subscriptionExchange() {
        return new DirectExchange(SUBSCRIPTION_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange invoiceExchange() {
        return new DirectExchange(INVOICE_EXCHANGE, true, false);
    }

    @Bean
    public Queue subscriptionEventsQueue() {
        return QueueBuilder.durable(SUBSCRIPTION_EVENTS_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", SUBSCRIPTION_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue invoiceEventsQueue() {
        return QueueBuilder.durable(INVOICE_EVENTS_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", INVOICE_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding subscriptionEventsBinding() {
        return BindingBuilder.bind(subscriptionEventsQueue()).to(subscriptionExchange()).with(SUBSCRIPTION_ROUTING_KEY);
    }

    @Bean
    public Binding invoiceEventsBinding() {
        return BindingBuilder.bind(invoiceEventsQueue()).to(invoiceExchange()).with(INVOICE_ROUTING_KEY);
    }
}
