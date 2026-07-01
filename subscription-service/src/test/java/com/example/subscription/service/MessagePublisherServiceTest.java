package com.example.subscription.service;

import com.example.subscription.entity.Invoice;
import com.example.subscription.enums.SubscriptionType;
import com.example.subscription.repository.InvoiceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessagePublisherServiceTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private InvoiceRepository invoiceRepository;

    @InjectMocks
    private MessagePublisherService publisherService;

    private Invoice invoice;

    @BeforeEach
    void setUp() {
        invoice = Invoice.builder()
                .id(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .subscriptionId(UUID.randomUUID())
                .billingDate(LocalDate.now())
                .amount(SubscriptionType.BASIC.getPrice())
                .subscriptionType(SubscriptionType.BASIC)
                .subscriptionName("Basic")
                .activationDate(LocalDate.now())
                .sentToBroker(false)
                .build();
    }

    @Test
    void publishInvoiceEvent_shouldMarkInvoiceSentOnSuccess() {
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));

        publisherService.publishInvoiceEvent(invoice);

        verify(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        assertThat(invoice.isSentToBroker()).isTrue();
        verify(invoiceRepository).save(invoice);
    }

    @Test
    void publishInvoiceEvent_shouldNotThrowAndLeaveInvoiceUnsentWhenBrokerUnavailable() {
        doThrow(new AmqpException("Connection refused"))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));

        publisherService.publishInvoiceEvent(invoice);

        assertThat(invoice.isSentToBroker()).isFalse();
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void retryUnsentInvoices_shouldResendAndMarkAsSent() {
        when(invoiceRepository.findAllBySentToBrokerFalse()).thenReturn(List.of(invoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));

        publisherService.retryUnsentInvoices();

        verify(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        assertThat(invoice.isSentToBroker()).isTrue();
    }

    @Test
    void retryUnsentInvoices_shouldDoNothingWhenNoUnsentInvoices() {
        when(invoiceRepository.findAllBySentToBrokerFalse()).thenReturn(List.of());

        publisherService.retryUnsentInvoices();

        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }
}
