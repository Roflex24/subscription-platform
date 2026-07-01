package com.example.cache.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CachedInvoice {
    private UUID invoiceId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate billingDate;

    private BigDecimal amount;
    private SubscriptionType subscriptionType;
    private String subscriptionName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate activationDate;
}
