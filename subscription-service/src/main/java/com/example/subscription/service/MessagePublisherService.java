package com.example.subscription.service;

import com.example.subscription.config.RabbitMQConfig;
import com.example.subscription.dto.InvoiceDto;
import com.example.subscription.dto.SubscriptionEvent;
import com.example.subscription.entity.Invoice;
import com.example.subscription.repository.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessagePublisherService {

    private final RabbitTemplate rabbitTemplate;
    private final InvoiceRepository invoiceRepository;

    public void publishSubscriptionEvent(SubscriptionEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.SUBSCRIPTION_EXCHANGE,
                    RabbitMQConfig.SUBSCRIPTION_ROUTING_KEY,
                    event
            );
            log.info("Published subscription event: {} for user {}", event.getEventType(), event.getUserId());
        } catch (AmqpException ex) {
            log.error("Failed to publish subscription event for user {}. Event: {}. Error: {}",
                    event.getUserId(), event.getEventType(), ex.getMessage());
        }
    }

    public void publishInvoiceEvent(Invoice invoice) {
        InvoiceDto.InvoiceEvent event = buildInvoiceEvent(invoice);
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.INVOICE_EXCHANGE,
                    RabbitMQConfig.INVOICE_ROUTING_KEY,
                    event
            );
            log.info("Published invoice event: {} for user {}", invoice.getId(), invoice.getUserId());
            markInvoiceSent(invoice);
        } catch (AmqpException ex) {
            log.error("Failed to publish invoice {} for user {}. Will retry later. Error: {}",
                    invoice.getId(), invoice.getUserId(), ex.getMessage());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void retryUnsentInvoices() {
        List<Invoice> unsent = invoiceRepository.findAllBySentToBrokerFalse();
        if (unsent.isEmpty()) return;
        log.info("Retrying {} unsent invoices", unsent.size());
        for (Invoice invoice : unsent) {
            try {
                InvoiceDto.InvoiceEvent event = buildInvoiceEvent(invoice);
                rabbitTemplate.convertAndSend(
                        RabbitMQConfig.INVOICE_EXCHANGE,
                        RabbitMQConfig.INVOICE_ROUTING_KEY,
                        event
                );
                markInvoiceSent(invoice);
                log.info("Retry succeeded for invoice {}", invoice.getId());
            } catch (AmqpException ex) {
                log.warn("Retry failed for invoice {}. Will try again later.", invoice.getId());
            }
        }
    }

    private void markInvoiceSent(Invoice invoice) {
        invoice.setSentToBroker(true);
        invoiceRepository.save(invoice);
    }

    private InvoiceDto.InvoiceEvent buildInvoiceEvent(Invoice invoice) {
        return InvoiceDto.InvoiceEvent.builder()
                .invoiceId(invoice.getId())
                .userId(invoice.getUserId())
                .billingDate(invoice.getBillingDate())
                .amount(invoice.getAmount())
                .subscriptionType(invoice.getSubscriptionType())
                .subscriptionName(invoice.getSubscriptionName())
                .activationDate(invoice.getActivationDate())
                .build();
    }
}
