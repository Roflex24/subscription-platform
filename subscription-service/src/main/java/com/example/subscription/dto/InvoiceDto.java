package com.example.subscription.dto;

import com.example.subscription.enums.SubscriptionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public class InvoiceDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private UUID id;
        private UUID userId;
        private LocalDate billingDate;
        private BigDecimal amount;
        private SubscriptionType subscriptionType;
        private String subscriptionName;
        private LocalDate activationDate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InvoiceEvent {
        private UUID invoiceId;
        private UUID userId;
        private LocalDate billingDate;
        private BigDecimal amount;
        private SubscriptionType subscriptionType;
        private String subscriptionName;
        private LocalDate activationDate;
    }
}
