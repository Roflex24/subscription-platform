package com.example.cache.listener;

import com.example.cache.config.RabbitMQConfig;
import com.example.cache.dto.CachedInvoice;
import com.example.cache.dto.InvoiceEvent;
import com.example.cache.repository.UserCacheRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvoiceEventListener {

    private final UserCacheRepository cacheRepository;

    @RabbitListener(queues = RabbitMQConfig.INVOICE_EVENTS_QUEUE)
    public void handle(InvoiceEvent event) {
        log.info("Received invoice event: {} for user {}", event.getInvoiceId(), event.getUserId());

        CachedInvoice cached = CachedInvoice.builder()
                .invoiceId(event.getInvoiceId())
                .billingDate(event.getBillingDate())
                .amount(event.getAmount())
                .subscriptionType(event.getSubscriptionType())
                .subscriptionName(event.getSubscriptionName())
                .activationDate(event.getActivationDate())
                .build();

        cacheRepository.appendInvoice(event.getUserId(), cached);
    }
}
