package com.example.subscription.service;

import com.example.subscription.dto.SubscriptionDto;
import com.example.subscription.dto.SubscriptionEvent;
import com.example.subscription.entity.Invoice;
import com.example.subscription.entity.Subscription;
import com.example.subscription.enums.SubscriptionType;
import com.example.subscription.exception.SubscriptionAlreadyActiveException;
import com.example.subscription.exception.SubscriptionNotFoundException;
import com.example.subscription.repository.InvoiceRepository;
import com.example.subscription.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final InvoiceRepository invoiceRepository;
    private final MessagePublisherService publisherService;

    @Transactional
    public SubscriptionDto.Response activate(SubscriptionDto.ActivateRequest request) {
        UUID userId = request.getUserId();
        SubscriptionType type = request.getType();

        if (subscriptionRepository.existsByUserIdAndActiveTrue(userId)) {
            throw new SubscriptionAlreadyActiveException(
                    "User " + userId + " already has an active subscription");
        }

        Subscription subscription = Subscription.builder()
                .userId(userId)
                .type(type)
                .activationDate(request.getActivationDate())
                .active(true)
                .build();

        try {
            subscription = subscriptionRepository.save(subscription);
            subscriptionRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new SubscriptionAlreadyActiveException(
                    "User " + userId + " already has an active subscription");
        }
        log.info("Activated subscription {} ({}) for user {}", subscription.getId(), type, userId);

        publisherService.publishSubscriptionEvent(toActivatedEvent(subscription));

        if (request.getActivationDate().isEqual(LocalDate.now())) {
            Invoice invoice = issueInvoice(subscription, request.getActivationDate());
            publisherService.publishInvoiceEvent(invoice);
        }

        return toResponse(subscription);
    }

    @Transactional
    public SubscriptionDto.Response deactivate(SubscriptionDto.DeactivateRequest request) {
        UUID userId = request.getUserId();
        SubscriptionType type = request.getType();

        Subscription subscription = subscriptionRepository
                .findByUserIdAndTypeAndActiveTrue(userId, type)
                .orElseThrow(() -> new SubscriptionNotFoundException(
                        "No active " + type + " subscription found for user " + userId));

        subscription.setActive(false);
        subscription.setDeactivationDate(LocalDate.now());
        subscription = subscriptionRepository.save(subscription);
        log.info("Deactivated subscription {} for user {}", subscription.getId(), userId);

        publisherService.publishSubscriptionEvent(toDeactivatedEvent(subscription));

        return toResponse(subscription);
    }

    @Transactional
    public Invoice issueInvoice(Subscription subscription, LocalDate billingDate) {
        // Idempotency guard: skip if already issued for this period
        Optional<Invoice> existing = invoiceRepository
                .findBySubscriptionIdAndBillingDate(subscription.getId(), billingDate);
        if (existing.isPresent()) {
            log.warn("Invoice already exists for subscription {} on {}", subscription.getId(), billingDate);
            return existing.get();
        }

        SubscriptionType type = subscription.getType();
        Invoice invoice = Invoice.builder()
                .userId(subscription.getUserId())
                .subscriptionId(subscription.getId())
                .billingDate(billingDate)
                .amount(type.getPrice())
                .subscriptionType(type)
                .subscriptionName(type.getDisplayName())
                .activationDate(subscription.getActivationDate())
                .sentToBroker(false)
                .build();

        invoice = invoiceRepository.save(invoice);
        log.info("Issued invoice {} ({} ₽) for subscription {} on {}",
                invoice.getId(), invoice.getAmount(), subscription.getId(), billingDate);
        return invoice;
    }

    private SubscriptionDto.Response toResponse(Subscription s) {
        SubscriptionDto.Response response = new SubscriptionDto.Response();
        response.setId(s.getId());
        response.setUserId(s.getUserId());
        response.setType(s.getType());
        response.setTypeName(s.getType().getDisplayName());
        response.setActivationDate(s.getActivationDate());
        response.setDeactivationDate(s.getDeactivationDate());
        response.setActive(s.isActive());
        return response;
    }

    private SubscriptionEvent toActivatedEvent(Subscription s) {
        return SubscriptionEvent.builder()
                .eventType(SubscriptionEvent.EventType.ACTIVATED)
                .subscriptionId(s.getId())
                .userId(s.getUserId())
                .subscriptionType(s.getType())
                .subscriptionName(s.getType().getDisplayName())
                .activationDate(s.getActivationDate())
                .active(true)
                .build();
    }

    private SubscriptionEvent toDeactivatedEvent(Subscription s) {
        return SubscriptionEvent.builder()
                .eventType(SubscriptionEvent.EventType.DEACTIVATED)
                .subscriptionId(s.getId())
                .userId(s.getUserId())
                .subscriptionType(s.getType())
                .subscriptionName(s.getType().getDisplayName())
                .activationDate(s.getActivationDate())
                .deactivationDate(s.getDeactivationDate())
                .active(false)
                .build();
    }
}
