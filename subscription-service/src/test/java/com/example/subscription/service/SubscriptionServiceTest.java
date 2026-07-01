package com.example.subscription.service;

import com.example.subscription.dto.SubscriptionDto;
import com.example.subscription.entity.Invoice;
import com.example.subscription.entity.Subscription;
import com.example.subscription.enums.SubscriptionType;
import com.example.subscription.exception.SubscriptionAlreadyActiveException;
import com.example.subscription.exception.SubscriptionNotFoundException;
import com.example.subscription.repository.InvoiceRepository;
import com.example.subscription.repository.SubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private MessagePublisherService publisherService;

    @InjectMocks
    private SubscriptionService subscriptionService;

    @Captor
    private ArgumentCaptor<Subscription> subscriptionCaptor;

    @Captor
    private ArgumentCaptor<Invoice> invoiceCaptor;

    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
    }

    @Test
    void activate_shouldCreateSubscriptionAndIssueFirstInvoice() {
        SubscriptionDto.ActivateRequest request = new SubscriptionDto.ActivateRequest();
        request.setUserId(userId);
        request.setType(SubscriptionType.BASIC);
        request.setActivationDate(LocalDate.now());

        when(subscriptionRepository.existsByUserIdAndActiveTrue(userId)).thenReturn(false);
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> {
            Subscription s = inv.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });
        when(invoiceRepository.findBySubscriptionIdAndBillingDate(any(), any())).thenReturn(Optional.empty());
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));

        SubscriptionDto.Response response = subscriptionService.activate(request);

        assertThat(response.getUserId()).isEqualTo(userId);
        assertThat(response.getType()).isEqualTo(SubscriptionType.BASIC);
        assertThat(response.isActive()).isTrue();

        verify(invoiceRepository).save(invoiceCaptor.capture());
        Invoice invoice = invoiceCaptor.getValue();
        assertThat(invoice.getAmount()).isEqualTo(SubscriptionType.BASIC.getPrice());
        assertThat(invoice.getUserId()).isEqualTo(userId);

        verify(publisherService).publishInvoiceEvent(any(Invoice.class));
        verify(publisherService).publishSubscriptionEvent(any());
    }

    @Test
    void activate_shouldThrowWhenUserAlreadyHasActiveSubscription() {
        SubscriptionDto.ActivateRequest request = new SubscriptionDto.ActivateRequest();
        request.setUserId(userId);
        request.setType(SubscriptionType.PRO);
        request.setActivationDate(LocalDate.now());

        when(subscriptionRepository.existsByUserIdAndActiveTrue(userId)).thenReturn(true);

        assertThatThrownBy(() -> subscriptionService.activate(request))
                .isInstanceOf(SubscriptionAlreadyActiveException.class)
                .hasMessageContaining(userId.toString());

        verify(subscriptionRepository, never()).save(any());
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void deactivate_shouldMarkSubscriptionInactive() {
        Subscription existing = Subscription.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .type(SubscriptionType.BASIC)
                .activationDate(LocalDate.now().minusDays(10))
                .active(true)
                .build();

        SubscriptionDto.DeactivateRequest request = new SubscriptionDto.DeactivateRequest();
        request.setUserId(userId);
        request.setType(SubscriptionType.BASIC);

        when(subscriptionRepository.findByUserIdAndTypeAndActiveTrue(userId, SubscriptionType.BASIC))
                .thenReturn(Optional.of(existing));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));

        SubscriptionDto.Response response = subscriptionService.deactivate(request);

        assertThat(response.isActive()).isFalse();
        assertThat(response.getDeactivationDate()).isEqualTo(LocalDate.now());
        verify(publisherService).publishSubscriptionEvent(any());
    }

    @Test
    void deactivate_shouldThrowWhenNoActiveSubscriptionFound() {
        SubscriptionDto.DeactivateRequest request = new SubscriptionDto.DeactivateRequest();
        request.setUserId(userId);
        request.setType(SubscriptionType.PRO);

        when(subscriptionRepository.findByUserIdAndTypeAndActiveTrue(userId, SubscriptionType.PRO))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> subscriptionService.deactivate(request))
                .isInstanceOf(SubscriptionNotFoundException.class);

        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    void activate_shouldTranslateDbConstraintViolationIntoDomainException() {
        SubscriptionDto.ActivateRequest request = new SubscriptionDto.ActivateRequest();
        request.setUserId(userId);
        request.setType(SubscriptionType.BASIC);
        request.setActivationDate(LocalDate.now());

        when(subscriptionRepository.existsByUserIdAndActiveTrue(userId)).thenReturn(false);
        when(subscriptionRepository.save(any(Subscription.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("duplicate key"));

        assertThatThrownBy(() -> subscriptionService.activate(request))
                .isInstanceOf(SubscriptionAlreadyActiveException.class);

        verify(invoiceRepository, never()).save(any());
        verify(publisherService, never()).publishSubscriptionEvent(any());
    }

    @Test
    void activate_withFutureActivationDate_shouldNotIssueInvoiceImmediately() {
        SubscriptionDto.ActivateRequest request = new SubscriptionDto.ActivateRequest();
        request.setUserId(userId);
        request.setType(SubscriptionType.PRO);
        request.setActivationDate(LocalDate.now().plusDays(5));

        when(subscriptionRepository.existsByUserIdAndActiveTrue(userId)).thenReturn(false);
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> {
            Subscription s = inv.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });

        SubscriptionDto.Response response = subscriptionService.activate(request);

        assertThat(response.isActive()).isTrue();
        assertThat(response.getActivationDate()).isEqualTo(LocalDate.now().plusDays(5));

        verify(invoiceRepository, never()).save(any());
        verify(publisherService, never()).publishInvoiceEvent(any());
        verify(publisherService).publishSubscriptionEvent(any());
    }

    @Test
    void issueInvoice_shouldNotDuplicateInvoiceForSameBillingDate() {
        Subscription subscription = Subscription.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .type(SubscriptionType.PRO)
                .activationDate(LocalDate.now())
                .active(true)
                .build();

        Invoice existing = Invoice.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .subscriptionId(subscription.getId())
                .billingDate(LocalDate.now())
                .amount(SubscriptionType.PRO.getPrice())
                .subscriptionType(SubscriptionType.PRO)
                .subscriptionName("PRO")
                .activationDate(subscription.getActivationDate())
                .sentToBroker(true)
                .build();

        when(invoiceRepository.findBySubscriptionIdAndBillingDate(subscription.getId(), LocalDate.now()))
                .thenReturn(Optional.of(existing));

        Invoice result = subscriptionService.issueInvoice(subscription, LocalDate.now());

        assertThat(result.getId()).isEqualTo(existing.getId());
        verify(invoiceRepository, never()).save(any());
    }
}
