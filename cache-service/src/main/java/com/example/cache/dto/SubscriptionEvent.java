package com.example.cache.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;


@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SubscriptionEvent {

    public enum EventType {
        ACTIVATED, DEACTIVATED
    }

    private EventType eventType;
    private UUID subscriptionId;
    private UUID userId;
    private SubscriptionType subscriptionType;
    private String subscriptionName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate activationDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate deactivationDate;

    private boolean active;
}
