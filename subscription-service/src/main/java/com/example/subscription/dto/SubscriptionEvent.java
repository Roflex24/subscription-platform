package com.example.subscription.dto;

import com.example.subscription.enums.SubscriptionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionEvent {
    public enum EventType {
        ACTIVATED, DEACTIVATED
    }

    private EventType eventType;
    private UUID subscriptionId;
    private UUID userId;
    private SubscriptionType subscriptionType;
    private String subscriptionName;
    private LocalDate activationDate;
    private LocalDate deactivationDate;
    private boolean active;
}
