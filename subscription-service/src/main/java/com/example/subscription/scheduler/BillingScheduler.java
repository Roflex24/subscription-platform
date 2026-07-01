package com.example.subscription.scheduler;

import com.example.subscription.entity.Invoice;
import com.example.subscription.entity.Subscription;
import com.example.subscription.repository.SubscriptionRepository;
import com.example.subscription.service.MessagePublisherService;
import com.example.subscription.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BillingScheduler {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionService subscriptionService;
    private final MessagePublisherService publisherService;

    @Scheduled(cron = "0 0 0 * * *")
    public void generateMonthlyInvoices() {
        LocalDate today = LocalDate.now();
        List<Subscription> active = subscriptionRepository.findAllByActiveTrue();
        log.info("Billing scheduler: checking {} active subscriptions for date {}", active.size(), today);

        for (Subscription subscription : active) {
            LocalDate activationDate = subscription.getActivationDate();

            if (activationDate.isAfter(today)) continue;

            boolean isBillingDay = today.getDayOfMonth() == activationDate.getDayOfMonth();
            if (isBillingDay) {
                try {
                    Invoice invoice = subscriptionService.issueInvoice(subscription, today);
                    publisherService.publishInvoiceEvent(invoice);
                } catch (Exception ex) {
                    log.error("Failed to issue invoice for subscription {}: {}",
                            subscription.getId(), ex.getMessage());
                }
            }
        }
    }

    @Scheduled(fixedDelay = 5 * 60 * 1000)
    public void retryUnsentInvoices() {
        publisherService.retryUnsentInvoices();
    }
}
