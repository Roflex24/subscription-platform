package com.example.cache.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;


@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class InvoiceEvent {
    private UUID invoiceId;
    private UUID userId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate billingDate;

    private BigDecimal amount;
    private SubscriptionType subscriptionType;
    private String subscriptionName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate activationDate;
}
