package com.example.subscription.entity;

import com.example.subscription.enums.SubscriptionType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
    name = "invoices",
    indexes = {
        @Index(name = "idx_invoices_user_id", columnList = "user_id"),
        @Index(name = "idx_invoices_subscription_id", columnList = "subscription_id"),
        @Index(name = "idx_invoices_billing_date", columnList = "billing_date")
    }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "subscription_id", nullable = false)
    private UUID subscriptionId;

    @Column(name = "billing_date", nullable = false)
    private LocalDate billingDate;

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "subscription_type", nullable = false)
    private SubscriptionType subscriptionType;

    @Column(name = "subscription_name", nullable = false)
    private String subscriptionName;

    @Column(name = "activation_date", nullable = false)
    private LocalDate activationDate;

    @Column(name = "sent_to_broker", nullable = false)
    private boolean sentToBroker;
}
